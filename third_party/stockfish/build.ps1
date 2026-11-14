<#
.SYNOPSIS
    Compila o Stockfish fixado em VERSION para as três ABIs do app (passo 29, doc 07).

.DESCRIPTION
    Do zero numa máquina com o Android SDK: baixa a fonte da tag fixada, confere o SHA-256,
    troca o padrão de "Use NNUE" para false (única mudança na fonte, ver LEIA-ME.md) e compila
    com o NDK e o CMake do SDK. Os binários ficam em saida\<abi>\stockfish.

    Requisitos: ANDROID_HOME com o NDK 30.0.16248370 e o CMake 4.1.2 (SDK Manager); Windows 10+
    (usa o tar.exe do sistema). Não precisa de make, Python nem Visual Studio.

.PARAMETER Abis
    ABIs a compilar. Padrão: as três do app.

.PARAMETER Limpar
    Apaga fonte\, construcao\ e saida\ antes de começar (simula a máquina limpa).

.PARAMETER Instalar
    Depois de compilar, copia cada binário para core\motor\src\main\jniLibs\<abi>\libstockfish.so
    (versionado no Git, passo 30) e regrava o SHA256SUMS, que o build do app confere.

.EXAMPLE
    .\third_party\stockfish\build.ps1
    .\third_party\stockfish\build.ps1 -Abis x86_64 -Limpar
    .\third_party\stockfish\build.ps1 -Instalar
#>
[CmdletBinding()]
param(
    [string[]] $Abis = @('arm64-v8a', 'armeabi-v7a', 'x86_64'),
    [switch] $Limpar,
    [switch] $Instalar
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

$VersaoNdk = '30.0.16248370'
$VersaoCmake = '4.1.2'
# Mesmo minSdk do app (gradle/libs.versions.toml, sdkMinimo)
$NivelApi = 26

$Raiz = $PSScriptRoot
$PastaFonte = Join-Path $Raiz 'fonte'
$PastaConstrucao = Join-Path $Raiz 'construcao'
$PastaSaida = Join-Path $Raiz 'saida'
$PastaJniLibs = Join-Path $Raiz '..\..\core\motor\src\main\jniLibs'
$ArquivoSomas = Join-Path $Raiz 'SHA256SUMS'

function Ler-Versao {
    $valores = @{}
    foreach ($linha in Get-Content (Join-Path $Raiz 'VERSION')) {
        if ($linha -match '^\s*([a-z0-9]+)\s*=\s*(.+?)\s*$') { $valores[$Matches[1]] = $Matches[2] }
    }
    foreach ($chave in 'tag', 'url', 'sha256') {
        if (-not $valores.ContainsKey($chave)) { throw "VERSION sem a chave '$chave'" }
    }
    return $valores
}

function Achar-Ferramentas {
    if (-not $env:ANDROID_HOME) { throw 'ANDROID_HOME não definido (ver README, seção Ambiente)' }
    $ndk = Join-Path $env:ANDROID_HOME "ndk\$VersaoNdk"
    $cmake = Join-Path $env:ANDROID_HOME "cmake\$VersaoCmake\bin\cmake.exe"
    $ninja = Join-Path $env:ANDROID_HOME "cmake\$VersaoCmake\bin\ninja.exe"
    $strip = Join-Path $ndk 'toolchains\llvm\prebuilt\windows-x86_64\bin\llvm-strip.exe'
    foreach ($caminho in $ndk, $cmake, $ninja, $strip) {
        if (-not (Test-Path $caminho)) { throw "Não achei $caminho. Instale o NDK $VersaoNdk e o CMake $VersaoCmake pelo SDK Manager." }
    }
    return @{ Ndk = $ndk; Cmake = $cmake; Ninja = $ninja; Strip = $strip }
}

function Preparar-Fonte($versao) {
    $src = Join-Path $PastaFonte "src"
    if (Test-Path (Join-Path $src 'main.cpp')) { return $src }

    New-Item -ItemType Directory -Force $PastaFonte | Out-Null
    $pacote = Join-Path $PastaFonte "$($versao.tag).tar.gz"
    Write-Host "Baixando $($versao.url)"
    Invoke-WebRequest -Uri $versao.url -OutFile $pacote -UseBasicParsing
    $hash = (Get-FileHash $pacote -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($hash -ne $versao.sha256.ToLowerInvariant()) {
        Remove-Item $pacote
        throw "SHA-256 diferente do fixado em VERSION: $hash"
    }

    $temporaria = Join-Path $PastaFonte 'extraida'
    New-Item -ItemType Directory -Force $temporaria | Out-Null
    & "$env:SystemRoot\System32\tar.exe" -xzf $pacote -C $temporaria
    if ($LASTEXITCODE -ne 0) { throw 'tar falhou ao extrair a fonte' }
    $pastaTag = Get-ChildItem $temporaria -Directory | Select-Object -First 1
    Move-Item (Join-Path $pastaTag.FullName 'src') $src
    Remove-Item -Recurse -Force $temporaria

    Aplicar-Mudancas $src
    return $src
}

# Única mudança na fonte do Stockfish (GPLv3 §5a: registrada no LEIA-ME.md). Sem a rede embutida,
# "Use NNUE" true faria o motor sair no primeiro "go"; com false ele usa a avaliação clássica
function Aplicar-Mudancas($src) {
    $arquivo = Join-Path $src 'ucioption.cpp'
    $texto = [IO.File]::ReadAllText($arquivo)
    $original = 'o["Use NNUE"]              << Option(true, on_use_NNUE);'
    if (-not $texto.Contains($original)) { throw "Não achei a opção 'Use NNUE' em ${arquivo}: a versão mudou?" }
    $texto = $texto.Replace($original, 'o["Use NNUE"]              << Option(false, on_use_NNUE); // XadrezBruxo: sem rede embutida')
    [IO.File]::WriteAllText($arquivo, $texto)
}

function Compilar($abi, $src, $ferramentas) {
    $construcao = Join-Path $PastaConstrucao $abi
    $toolchain = Join-Path $ferramentas.Ndk 'build\cmake\android.toolchain.cmake'
    Write-Host "== $abi"
    & $ferramentas.Cmake -S $Raiz -B $construcao -G Ninja `
        "-DCMAKE_MAKE_PROGRAM=$($ferramentas.Ninja)" `
        "-DCMAKE_TOOLCHAIN_FILE=$toolchain" `
        "-DANDROID_ABI=$abi" "-DANDROID_PLATFORM=android-$NivelApi" '-DANDROID_STL=c++_static' `
        '-DCMAKE_BUILD_TYPE=Release' "-DFONTE=$src" | Out-Host
    if ($LASTEXITCODE -ne 0) { throw "cmake falhou para $abi" }
    & $ferramentas.Cmake --build $construcao | Out-Host
    if ($LASTEXITCODE -ne 0) { throw "a compilação falhou para $abi" }

    $destino = Join-Path $PastaSaida $abi
    New-Item -ItemType Directory -Force $destino | Out-Null
    $binario = Join-Path $destino 'stockfish'
    # Sem símbolos de depuração: o binário cai de alguns MB para menos de 1 MB
    & $ferramentas.Strip --strip-unneeded -o $binario (Join-Path $construcao 'stockfish') | Out-Host
    if ($LASTEXITCODE -ne 0) { throw "llvm-strip falhou para $abi" }
    return Get-Item $binario
}

# Copia para o app com nome de biblioteca: só assim o Android o extrai para o nativeLibraryDir,
# o único lugar de onde o app pode executá-lo (doc 07). O SHA256SUMS cobre as ABIs instaladas
function Instalar-Binarios($binarios) {
    foreach ($binario in $binarios) {
        $destino = Join-Path $PastaJniLibs $binario.Directory.Name
        New-Item -ItemType Directory -Force $destino | Out-Null
        Copy-Item $binario.FullName (Join-Path $destino 'libstockfish.so') -Force
    }
    $instalados = Get-ChildItem $PastaJniLibs -Recurse -Filter 'libstockfish.so' | Sort-Object { $_.Directory.Name }
    $linhas = foreach ($so in $instalados) {
        $hash = (Get-FileHash $so.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
        "$hash  $($so.Directory.Name)/libstockfish.so"
    }
    # LF e sem BOM: o Gradle lê o arquivo em qualquer sistema
    [IO.File]::WriteAllText($ArquivoSomas, (($linhas -join "`n") + "`n"))
    Write-Host "Instalado em $((Resolve-Path $PastaJniLibs).Path); somas em $ArquivoSomas"
}

if ($Limpar) {
    foreach ($pasta in $PastaFonte, $PastaConstrucao, $PastaSaida) {
        if (Test-Path $pasta) { Remove-Item -Recurse -Force $pasta }
    }
}

$versao = Ler-Versao
$ferramentas = Achar-Ferramentas
$src = Preparar-Fonte $versao
$resultados = foreach ($abi in $Abis) { Compilar $abi $src $ferramentas }

Write-Host ''
Write-Host "Stockfish $($versao.tag) compilado:"
foreach ($binario in $resultados) {
    $hash = (Get-FileHash $binario.FullName -Algorithm SHA256).Hash.Substring(0, 16).ToLowerInvariant()
    '{0,-12} {1,9:N0} bytes  sha256 {2}...' -f $binario.Directory.Name, $binario.Length, $hash
}

if ($Instalar) { Instalar-Binarios $resultados }

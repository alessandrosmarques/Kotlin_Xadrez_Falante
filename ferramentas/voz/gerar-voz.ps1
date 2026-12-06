<#
Gera o áudio das falas de uma peça com uma voz de síntese do Windows (ADR-007, áudio por peça).

Lê as falas do sotaque da peça que ela pode dizer (as gerais e as do temperamento dela), sintetiza o
`textoAudio` (ou o `texto`, se não houver) e grava `audio/<idioma>/<peça>/<id>.ogg` nos assets do
:core:dialogo, em Vorbis mono. Precisa do ffmpeg (winget install Gyan.FFmpeg); ele só roda aqui, não
vai para o app.

Exemplo (o Peão de a2, caipira e otimista, com a voz Daniel):
  .\ferramentas\voz\gerar-voz.ps1 -Peca peao-a2 -Sotaque caipira -Temperamento otimista -Voz "Microsoft Daniel"

Atenção: confira a licença da voz antes de publicar o app com o áudio gerado (doc 06).
#>
param(
  [Parameter(Mandatory)][string]$Peca,
  [Parameter(Mandatory)][string]$Sotaque,
  [Parameter(Mandatory)][string]$Temperamento,
  [string]$Voz = 'Microsoft Daniel',
  [string]$Tom = '+0%',
  [string]$Ritmo = '+0%',
  [string]$Idioma = 'pt-BR',
  [string]$Ffmpeg = (Get-Command ffmpeg -ErrorAction SilentlyContinue).Source,
  [string[]]$Somente = @()
)
$ErrorActionPreference = 'Stop'
if (-not $Ffmpeg) {
  $Ffmpeg = (Get-ChildItem "$env:LOCALAPPDATA\Microsoft\WinGet\Packages" -Recurse -Filter ffmpeg.exe -ErrorAction SilentlyContinue | Select-Object -First 1).FullName
}
if (-not $Ffmpeg) { throw 'ffmpeg não encontrado: winget install Gyan.FFmpeg' }

$raiz = Resolve-Path (Join-Path $PSScriptRoot '..\..')
$assets = Join-Path $raiz 'core\dialogo\src\main\assets'
$banco = Get-Content (Join-Path $assets "falas\$Idioma\$Sotaque.json") -Raw -Encoding UTF8 | ConvertFrom-Json
$falas = $banco.falas | Where-Object { -not $_.temperamentos -or ($_.temperamentos -contains $Temperamento) }
if ($Somente) { $falas = $falas | Where-Object { $Somente -contains $_.id } }
$destino = Join-Path $assets "audio\$Idioma\$Peca"
New-Item -ItemType Directory -Force $destino | Out-Null
$temporario = Join-Path ([IO.Path]::GetTempPath()) "xadrezbruxo-voz"
New-Item -ItemType Directory -Force $temporario | Out-Null

# Síntese pela API do Windows (WinRT): tem as vozes "OneCore", como a Daniel, que o System.Speech não vê
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$null = [Windows.Media.SpeechSynthesis.SpeechSynthesizer, Windows.Media.SpeechSynthesis, ContentType = WindowsRuntime]
$null = [Windows.Storage.Streams.DataReader, Windows.Storage.Streams, ContentType = WindowsRuntime]
$asTask = [System.WindowsRuntimeSystemExtensions].GetMethods() |
  Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' } |
  Select-Object -First 1
function Esperar($operacao, [Type]$tipo) {
  $tarefa = $asTask.MakeGenericMethod($tipo).Invoke($null, @($operacao)); $tarefa.Wait(); $tarefa.Result
}
$sintetizador = New-Object Windows.Media.SpeechSynthesis.SpeechSynthesizer
$vozes = [Windows.Media.SpeechSynthesis.SpeechSynthesizer]::AllVoices | ForEach-Object DisplayName
if ($vozes -notcontains $Voz) { throw "Voz '$Voz' não instalada. Vozes: $($vozes -join ', ')" }

foreach ($fala in $falas) {
  $texto = if ($fala.textoAudio) { $fala.textoAudio } else { $fala.texto }
  # A voz vai no SSML: no PowerShell 5.1, atribuir SpeechSynthesizer.Voice falha na conversão de tipo
  # Tom e ritmo pelo <prosody>: a mesma voz soa diferente em cada temperamento
  $ssml = "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='$Idioma'><voice name='$Voz'>" +
    "<prosody pitch='$Tom' rate='$Ritmo'>" + [Security.SecurityElement]::Escape($texto) + '</prosody></voice></speak>'
  $fluxo = Esperar ($sintetizador.SynthesizeSsmlToStreamAsync($ssml)) ([Windows.Media.SpeechSynthesis.SpeechSynthesisStream])
  $leitor = New-Object Windows.Storage.Streams.DataReader($fluxo.GetInputStreamAt(0))
  $tamanho = [uint32]$fluxo.Size
  $null = Esperar ($leitor.LoadAsync($tamanho)) ([uint32])
  $bytes = New-Object byte[] $tamanho; $leitor.ReadBytes($bytes)
  $wav = Join-Path $temporario "$($fala.id).wav"
  [IO.File]::WriteAllBytes($wav, $bytes)
  $ogg = Join-Path $destino "$($fala.id).ogg"
  # Vorbis mono a 22 kHz: tocado por qualquer Android 8+ e pequeno (fala curta, poucos KB)
  & $Ffmpeg -hide_banner -loglevel error -y -i $wav -ac 1 -ar 22050 -c:a libvorbis -q:a 3 $ogg
  "$($fala.id).ogg  ($([math]::Round((Get-Item $ogg).Length / 1KB, 1)) KB)  $texto"
}
Remove-Item -Recurse -Force $temporario
"$(@($falas).Count) falas em $destino"

<#
Gera a voz das 16 peças (o nome do script ficou do tempo em que só os peões falavam): vozes neurais
locais escolhidas pelo responsável em 06/12/2026, Kokoro (pm_alex, pf_dora, pm_santa) e Piper (cadu,
faber), no ritmo do temperamento de cada uma. A tabela de peça, motor e voz fica em
gerar_vozes_neurais.py. Antes, rode uma vez preparar-vozes-neurais.ps1.

  .\ferramentas\voz\gerar-vozes-dos-peoes.ps1            # as 16
  .\ferramentas\voz\gerar-vozes-dos-peoes.ps1 -Somente peao-b2,rei-e1

A voz anterior (Microsoft Daniel do Windows) ainda pode ser gerada peça a peça por gerar-voz.ps1.
#>
param(
  [string[]]$Somente = @(),
  [string]$Base = "$env:LOCALAPPDATA\xadrezbruxo-voz",
  [string]$Ffmpeg = (Get-Command ffmpeg -ErrorAction SilentlyContinue).Source
)
$ErrorActionPreference = 'Stop'
$python = "$Base\venv\Scripts\python.exe"
if (-not (Test-Path $python)) { throw 'Ambiente das vozes não encontrado: rode .\ferramentas\voz\preparar-vozes-neurais.ps1' }
if (-not $Ffmpeg) { throw 'ffmpeg não encontrado: winget install Gyan.FFmpeg' }

$argumentos = @((Join-Path $PSScriptRoot 'gerar_vozes_neurais.py'), '--base', $Base, '--ffmpeg', $Ffmpeg)
if ($Somente) { $argumentos += @('--somente') + $Somente }
# Os avisos do Piper vão para o stderr; com 'Stop', o PowerShell 5.1 os trataria como erro
$ErrorActionPreference = 'Continue'
& $python @argumentos 2>&1 | Where-Object { "$_" -notmatch 'Missing phoneme' } | ForEach-Object { "$_" }
if ($LASTEXITCODE -ne 0) { throw 'a geração das vozes falhou' }

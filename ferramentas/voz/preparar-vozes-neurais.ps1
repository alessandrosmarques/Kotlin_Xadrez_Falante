<#
Prepara o ambiente das vozes neurais dos peões (06/12/2026): um Python isolado com o Piper e o
Kokoro e os modelos de voz, fora do repositório (em %LOCALAPPDATA%\xadrezbruxo-voz, ~600 MB).
Nada disso vai para o app: só os .ogg gerados.

  .\ferramentas\voz\preparar-vozes-neurais.ps1
  .\ferramentas\voz\gerar-vozes-dos-peoes.ps1

Precisa do Python 3.11 (py -3.11) e do ffmpeg (winget install Gyan.FFmpeg).
Licenças: Piper (MIT), vozes cadu e faber (dados CC0), Kokoro (Apache 2.0). O espeak-ng (GPLv3),
usado pelos dois para a pronúncia, só roda aqui.
#>
param([string]$Base = "$env:LOCALAPPDATA\xadrezbruxo-voz")
$ErrorActionPreference = 'Stop'

New-Item -ItemType Directory -Force "$Base\piper", "$Base\kokoro" | Out-Null
if (-not (Test-Path "$Base\venv\Scripts\python.exe")) { py -3.11 -m venv "$Base\venv" }
# Versões fixas: outra versão do motor muda a voz gerada
& "$Base\venv\Scripts\python.exe" -m pip install -q piper-tts==1.9.0 kokoro-onnx==0.6.1 onnxruntime==1.32.0 soundfile==0.14.0
if ($LASTEXITCODE -ne 0) { throw 'pip install falhou' }

$piper = 'https://huggingface.co/rhasspy/piper-voices/resolve/main/pt/pt_BR'
$kokoro = 'https://github.com/thewh1teagle/kokoro-onnx/releases/download/model-files-v1.0'
# Arquivo, endereço e SHA-256 conferido no download
$modelos = @(
  @('piper\pt_BR-cadu-medium.onnx', "$piper/cadu/medium/pt_BR-cadu-medium.onnx", 'd5a662e3f606d5a49dd29ba9ce90c304ae45dd9543f8b0c773bcb0de282499de'),
  @('piper\pt_BR-cadu-medium.onnx.json', "$piper/cadu/medium/pt_BR-cadu-medium.onnx.json", '28c27ae86debf5e304176c5be533bbb3a483e456f42272eeb7dbfede48dae741'),
  @('piper\pt_BR-faber-medium.onnx', "$piper/faber/medium/pt_BR-faber-medium.onnx", '75e913eb463db0b6ac7ddf68d3e4c9ac19ace36dc3b710a81039b448352b8ffc'),
  @('piper\pt_BR-faber-medium.onnx.json', "$piper/faber/medium/pt_BR-faber-medium.onnx.json", '6b6801319e5a70aa4d75c63343515f55d1cd671ecd1ac511586bc16216812261'),
  @('kokoro\kokoro-v1.0.onnx', "$kokoro/kokoro-v1.0.onnx", '7d5df8ecf7d4b1878015a32686053fd0eebe2bc377234608764cc0ef3636a6c5'),
  @('kokoro\voices-v1.0.bin', "$kokoro/voices-v1.0.bin", 'bca610b8308e8d99f32e6fe4197e7ec01679264efed0cac9140fe9c29f1fbf7d')
)
foreach ($m in $modelos) {
  $arquivo = Join-Path $Base $m[0]
  if (-not (Test-Path $arquivo)) {
    "baixando $($m[0])"
    Invoke-WebRequest -Uri $m[1] -OutFile $arquivo -UseBasicParsing
  }
  $hash = (Get-FileHash $arquivo -Algorithm SHA256).Hash.ToLower()
  if ($hash -ne $m[2]) { Remove-Item $arquivo; throw "SHA-256 diferente em $($m[0]): baixe de novo" }
}
"Ambiente pronto em $Base"

# Renderiza o wireframe (HTML/SVG) em JPG usando o Chrome instalado, sem abrir janela.
# Uso: .\renderizar.ps1                       (gera wireframe-tabuleiro.jpg ao lado deste script)
#      .\renderizar.ps1 -Html <arq.html> -Jpg <arq.jpg> [-Largura 1080 -Altura 2400]
param(
  [string]$Html = (Join-Path $PSScriptRoot 'wireframe-tabuleiro.html'),
  [string]$Jpg = (Join-Path $PSScriptRoot 'wireframe-tabuleiro.jpg'),
  [int]$Largura = 1080,
  [int]$Altura = 1350
)
Add-Type -AssemblyName System.Drawing
$chrome = @("$env:ProgramFiles\Google\Chrome\Application\chrome.exe", "${env:ProgramFiles(x86)}\Google\Chrome\Application\chrome.exe", "$env:LOCALAPPDATA\Google\Chrome\Application\chrome.exe") | Where-Object { Test-Path $_ } | Select-Object -First 1
if (-not $chrome) { throw 'Chrome não encontrado.' }
$Html = (Resolve-Path $Html).Path
$png = [IO.Path]::ChangeExtension($Jpg, '.png')
# Perfil temporário fora do projeto, para não misturar com o Chrome do usuário
$perfil = Join-Path $env:TEMP 'xadrezbruxo-chrome-render'
$url = 'file:///' + ($Html -replace '\\', '/')
Start-Process -FilePath $chrome -ArgumentList @('--headless=new', '--disable-gpu', '--hide-scrollbars', "--user-data-dir=$perfil", "--window-size=$Largura,$Altura", '--virtual-time-budget=3000', "--screenshot=$png", $url) -Wait -WindowStyle Hidden
$img = [System.Drawing.Image]::FromFile($png)
$codec = [System.Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object { $_.MimeType -eq 'image/jpeg' }
$params = New-Object System.Drawing.Imaging.EncoderParameters 1
$params.Param[0] = New-Object System.Drawing.Imaging.EncoderParameter ([System.Drawing.Imaging.Encoder]::Quality), 92L
$img.Save($Jpg, $codec, $params)
$tam = "$($img.Width)x$($img.Height)"
$img.Dispose()
Remove-Item $png
"$tam -> $Jpg"

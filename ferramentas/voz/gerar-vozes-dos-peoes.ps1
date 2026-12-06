<#
Gera a voz dos 8 peões (03/12/2026): todos com a voz Microsoft Daniel do Windows, cada um com o tom e
o ritmo do temperamento, para soarem diferentes. Sotaque e temperamento vêm do elenco
(core/personalidade/src/main/resources/catalogo/elenco.json).

  .\ferramentas\voz\gerar-vozes-dos-peoes.ps1            # os 8
  .\ferramentas\voz\gerar-vozes-dos-peoes.ps1 -Somente peao-b2,peao-h2
#>
param([string[]]$Somente = @())
$ErrorActionPreference = 'Stop'

# Peça, sotaque, temperamento, tom, ritmo
$peoes = @(
  @('peao-a2', 'caipira', 'otimista', '+0%', '+0%'),            # o primeiro com voz: como saiu
  @('peao-b2', 'carioca', 'agitado', '+8%', '+20%'),            # agitado: rápido e mais agudo
  @('peao-c2', 'italiano', 'dramatico', '+12%', '+5%'),         # dramático: agudo, quase no ritmo
  @('peao-d2', 'gaucho', 'valente', '-10%', '+0%'),             # valente: grave e firme
  @('peao-e2', 'mineiro', 'medroso', '+15%', '+10%'),           # medroso: agudo e apressado
  @('peao-f2', 'nordestino', 'esperto-piadista', '+5%', '+10%'),# piadista: leve e ligeiro
  @('peao-g2', 'ingles', 'formal', '-5%', '-10%'),              # formal: pausado e sério
  @('peao-h2', 'caipira', 'preguicoso', '-12%', '-20%')         # preguiçoso: lento e grave
)
foreach ($p in $peoes) {
  if ($Somente -and ($Somente -notcontains $p[0])) { continue }
  "== $($p[0]) ($($p[1]), $($p[2]), tom $($p[3]), ritmo $($p[4]))"
  & (Join-Path $PSScriptRoot 'gerar-voz.ps1') -Peca $p[0] -Sotaque $p[1] -Temperamento $p[2] -Tom $p[3] -Ritmo $p[4] | Select-Object -Last 1
}

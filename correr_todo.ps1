$ErrorActionPreference = "Stop"

Write-Host "`n[1/3] EJECUTANDO ETAPA 1: C..." -ForegroundColor Cyan
Set-Location "$PSScriptRoot\etapa1_c"
.\cemestre_c.exe

Write-Host "`n[2/3] EJECUTANDO ETAPA 2: RACKET..." -ForegroundColor Cyan
Set-Location "$PSScriptRoot\etapa2_racket"
& "C:\Program Files\Racket\Racket.exe" test.rkt

Write-Host "`n[3/3] EJECUTANDO ETAPA 3: PROLOG..." -ForegroundColor Cyan
Set-Location "$PSScriptRoot\etapa3_prolog"
$swipl = Get-Command swipl -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source
if (-not $swipl) {
    $swipl = Get-ChildItem -Path "C:\" -Filter "swipl.exe" -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1 -ExpandProperty FullName
}
if (-not $swipl) { throw "No se encontro swipl.exe en el sistema." }
& $swipl -q -s main.pl -g "main, halt."

Set-Location "$PSScriptRoot"
Write-Host "`n>>> LISTO! Todos los JSON en data/ fueron regenerados." -ForegroundColor Green

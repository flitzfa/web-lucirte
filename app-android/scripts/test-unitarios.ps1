<#
.SYNOPSIS
  Corre los tests unitarios de Lucirte Admin en una ruta sin tildes.

.DESCRIPTION
  La carpeta del proyecto ("...\Páginas\web-lucirte") tiene una tilde. En Windows, Gradle le
  pasa al proceso de los tests el classpath en un archivo (@argfile) y la tilde queda mal
  codificada: el runner no encuentra las clases y tira ClassNotFoundException.

  Este script copia el proyecto a %USERPROFILE%\.lucirte-admin\workdir (ruta 100% ASCII) y corre
  ahí `gradlew.bat testDebugUnitTest`. No toca el proyecto original ni deja nada en el repo.

.EXAMPLE
  .\scripts\test-unitarios.ps1
  .\scripts\test-unitarios.ps1 -Filter "com.lucirte.admin.data.*"
#>
param(
  [string]$Filter = "",
  [string]$WorkDir = (Join-Path $env:USERPROFILE ".lucirte-admin\workdir")
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot

Write-Host "== Lucirte Admin · tests unitarios ==" -ForegroundColor Cyan
Write-Host "Origen : $projectRoot"
Write-Host "Copia  : $WorkDir"

if (Test-Path -LiteralPath $WorkDir) { Remove-Item -LiteralPath $WorkDir -Recurse -Force }
New-Item -ItemType Directory -Force -Path $WorkDir | Out-Null

$exclude = @("build", ".gradle", ".git", ".kotlin", "node_modules", "scripts")
$files = Get-ChildItem -LiteralPath $projectRoot -Recurse -File -Force |
  Where-Object {
    $relative = $_.FullName.Substring($projectRoot.Length).TrimStart('\')
    $parts = $relative -split '\\'
    -not ($parts | Where-Object { $exclude -contains $_ })
  }

foreach ($file in $files) {
  $relative = $file.FullName.Substring($projectRoot.Length).TrimStart('\')
  $target = Join-Path $WorkDir $relative
  $targetDir = Split-Path -Parent $target
  if (-not (Test-Path -LiteralPath $targetDir)) { New-Item -ItemType Directory -Force -Path $targetDir | Out-Null }
  Copy-Item -LiteralPath $file.FullName -Destination $target -Force
}
Write-Host "Archivos copiados: $($files.Count)"

Push-Location $WorkDir
try {
  $gradleArgs = @("testDebugUnitTest", "--console=plain")
  if ($Filter) { $gradleArgs += @("--tests", $Filter) }
  & .\gradlew.bat @gradleArgs
  $code = $LASTEXITCODE
} finally {
  Pop-Location
}

if ($code -eq 0) {
  Write-Host "== Tests OK ==" -ForegroundColor Green
} else {
  Write-Host "== Tests FALLARON (código $code) ==" -ForegroundColor Red
}
exit $code

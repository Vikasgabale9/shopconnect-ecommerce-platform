$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")
mvn -B clean verify
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

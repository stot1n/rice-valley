$ErrorActionPreference = 'Stop'
& "$PSScriptRoot/gradlew.bat" -p "$PSScriptRoot" build windowsExeZip
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

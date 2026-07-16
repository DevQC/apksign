$ErrorActionPreference = "Stop"
Set-Location (Split-Path -Parent $PSScriptRoot)
$jar = "protector-cli\build\libs\protector-cli-all.jar"
if (!(Test-Path $jar)) {
  .\gradlew.bat :protector-cli:shadowJar
}
java -jar $jar @args

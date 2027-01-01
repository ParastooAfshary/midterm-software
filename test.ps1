$ErrorActionPreference = "Stop"
[Console]::InputEncoding = [System.Text.UTF8Encoding]::new($false)
[Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false)
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force out/test | Out-Null
$files = Get-ChildItem src/main/java,src/test/java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
& javac --release 17 -encoding UTF-8 -d out/test @files
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -cp out/test dailytasks.AcceptanceTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -cp out/test dailytasks.EdgeCaseTest
exit $LASTEXITCODE

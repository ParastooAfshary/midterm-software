$ErrorActionPreference = "Stop"
[Console]::InputEncoding = [System.Text.UTF8Encoding]::new($false)
[Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false)
Set-Location $PSScriptRoot
if (-not (Get-Command javac -ErrorAction SilentlyContinue)) {
    throw "Install JDK 17 or newer and add its bin directory to PATH."
}
New-Item -ItemType Directory -Force out/main | Out-Null
$files = Get-ChildItem src/main/java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
& javac --release 17 -encoding UTF-8 -d out/main @files
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -cp out/main dailytasks.Main
exit $LASTEXITCODE

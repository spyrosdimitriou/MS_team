# Builds MS Classroom into one runnable file: dist\MS_Classroom.jar
# Run it from the project folder in PowerShell:   .\build.ps1
# Needs a JDK 17 or newer (javac and jar on the PATH). No other tools or libraries.

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

# 1. Start from empty folders so no old .class files end up in the jar
Remove-Item -Recurse -Force build, dist -ErrorAction SilentlyContinue
New-Item -ItemType Directory build\classes, build\test, dist | Out-Null

# 2. Compile the application (only src, so the tests are not inside the jar)
$sources = (Get-ChildItem -Recurse src -Filter *.java).FullName
javac -encoding UTF-8 --release 17 -d build\classes $sources
if ($LASTEXITCODE -ne 0) { throw "Compiling the application failed." }

# 3. Run the automatic checks first: never package a version that fails them
javac -encoding UTF-8 --release 17 -cp build\classes -d build\test test\SelfTest.java
if ($LASTEXITCODE -ne 0) { throw "Compiling SelfTest failed." }
java "-Djava.awt.headless=true" -cp "build\classes;build\test" SelfTest
if ($LASTEXITCODE -ne 0) { throw "SelfTest failed - the jar was not built." }

# 4. Package: --main-class writes "Main-Class: Main" into the manifest, which makes the jar runnable
jar --create --file dist\MS_Classroom.jar --main-class Main -C build\classes .
if ($LASTEXITCODE -ne 0) { throw "Creating the jar failed." }

Write-Host ""
Write-Host "Built dist\MS_Classroom.jar"
Write-Host "Run it with:  java -jar dist\MS_Classroom.jar"

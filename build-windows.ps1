# Builds a ready-to-run Windows version of MS Classroom: dist\MS_Classroom_Windows.zip
# Inside the zip is a folder "MS Classroom" with "MS Classroom.exe" and its own small Java, so the person
# who receives it does not need to install Java. Run it from the project folder in PowerShell:
#     .\build-windows.ps1
# Needs a JDK 17 or newer with jpackage (it is part of the JDK).

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

# 1. The normal build: compiles the code, runs the automatic checks and makes dist\MS_Classroom.jar
& "$PSScriptRoot\build.ps1"

# 2. The icon of the .exe: the same "MS" icon as the windows of the app
New-Item -ItemType Directory -Force build\tools | Out-Null
javac -encoding UTF-8 -d build\tools -cp build\classes tools\MakeIcon.java
if ($LASTEXITCODE -ne 0) { throw "Compiling MakeIcon failed." }
java -cp "build\classes;build\tools" MakeIcon build\MS_Classroom.ico
if ($LASTEXITCODE -ne 0) { throw "Making the icon failed." }

# 3. jpackage puts the jar, a small Java (only the parts the app uses) and the .exe in one folder
Remove-Item -Recurse -Force build\jpackage-input, build\windows -ErrorAction SilentlyContinue
New-Item -ItemType Directory build\jpackage-input | Out-Null
Copy-Item dist\MS_Classroom.jar build\jpackage-input\
jpackage --type app-image `
    --name "MS Classroom" `
    --input build\jpackage-input `
    --main-jar MS_Classroom.jar `
    --main-class Main `
    --add-modules java.base,java.desktop `
    --icon build\MS_Classroom.ico `
    --app-version 1.0 `
    --vendor "Team MS" `
    --description "MS Classroom - course management system" `
    --dest build\windows
if ($LASTEXITCODE -ne 0) { throw "jpackage failed." }

# 4. The current data goes next to the .exe, so the Windows version opens with the team's data
#    (without it, the program starts with the sample data of DataStoreImpl)
if (Test-Path ms-classroom-data.ser) {
    Copy-Item ms-classroom-data.ser "build\windows\MS Classroom\"
}

# 5. One zip that can be sent (through Google Drive, OneDrive or WeTransfer - email blocks programs)
Remove-Item dist\MS_Classroom_Windows.zip -ErrorAction SilentlyContinue
Compress-Archive -Path "build\windows\MS Classroom" -DestinationPath dist\MS_Classroom_Windows.zip

Write-Host ""
Write-Host "Built dist\MS_Classroom_Windows.zip"
Write-Host "Unzip it and double-click 'MS Classroom\MS Classroom.exe'. No Java needs to be installed."

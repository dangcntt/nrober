$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root

$jdkBin = 'C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot\bin'
$javac = Join-Path $jdkBin 'javac.exe'
$jar = Join-Path $jdkBin 'jar.exe'

$outClasses = Join-Path $root 'out\production\Mod-NRO237-Java'
$outDir = Join-Path $root 'Builds'
$outJar = Join-Path $outDir 'TraThuTuoiTho.jar'

if (Test-Path $outClasses) { Remove-Item $outClasses -Recurse -Force }
New-Item -ItemType Directory -Force -Path $outClasses | Out-Null
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

$sourcesFile = Join-Path $root 'sources_build.txt'
$javaFiles = Get-ChildItem (Join-Path $root 'src') -Recurse -Filter '*.java' | ForEach-Object { $_.FullName }
[System.IO.File]::WriteAllLines($sourcesFile, $javaFiles, [System.Text.UTF8Encoding]::new($false))
Write-Host "Compiling $($javaFiles.Count) Java sources..."

& $javac -source 8 -target 8 -encoding UTF-8 -cp 'lib\cldcapi10-2.0.4.jar;lib\midp_2.1.jar;AngelChipEmulator.jar' -d $outClasses "@$sourcesFile"
$javacExit = $LASTEXITCODE
Remove-Item $sourcesFile -Force -ErrorAction SilentlyContinue
if ($javacExit -ne 0) {
    Write-Error "Compilation failed (exit $javacExit)"
    exit $javacExit
}

Copy-Item -Path (Join-Path $root 'data\*') -Destination $outClasses -Recurse -Force
if (Test-Path $outJar) { Remove-Item $outJar -Force }

& $jar cfm $outJar (Join-Path $root 'data\META-INF\MANIFEST.MF') -C $outClasses .
$jarExit = $LASTEXITCODE
if ($jarExit -ne 0) {
    Write-Error "Packaging JAR failed (exit $jarExit)"
    exit $jarExit
}

$info = Get-Item $outJar
Write-Host "SUCCESS: $($info.FullName) ($([math]::Round($info.Length/1KB, 1)) KB)"

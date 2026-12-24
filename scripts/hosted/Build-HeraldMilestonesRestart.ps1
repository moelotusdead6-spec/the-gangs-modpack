param([Parameter(Mandatory = $true)][string]$WorkDirectory)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..\..')).Path
$work = (Resolve-Path -LiteralPath $WorkDirectory).Path
$helper = 'gangs-blood-moon-restart-1.0.81-r4.jar'
$predecessor = 'gangs-collection-log-restart-1.0.97.jar'
$minotar = 'gangs-minotar-restart-1.0.96.jar'
$firstKill = Join-Path $repo 'artifacts\gangs-first-kill-restart-1.0.95.jar'
$helperSource = Join-Path $repo "artifacts\$helper"
$predecessorSource = Join-Path $repo "artifacts\$predecessor"
$minotarSource = Join-Path $repo "artifacts\$minotar"
$classes = Join-Path $work 'classes'
$payload = Join-Path $classes 'herald-milestones-1.0.98-payload'
$tests = Join-Path $work 'tests'
$manifest = Join-Path $work 'MANIFEST.MF'
$output = Join-Path $work 'gangs-herald-milestones-restart-1.0.98.jar'
$mod = Join-Path $repo 'artifacts\goldclaim-1.0.98.jar'
$old = Join-Path $work 'goldclaim-1.0.95.jar'
if ((Get-FileHash -LiteralPath $helperSource).Hash -ne 'fd55007026e30a28def8211010ffd364fbbbaee8ccf1f4181dfaa260e6beec76' -or
    (Get-FileHash -LiteralPath $predecessorSource).Hash -ne '6a0a1807281aa27a235c3e8af133c63d1d8dabf2d897ba3dc9d7a55d69d10158' -or
    (Get-FileHash -LiteralPath $minotarSource).Hash -ne 'f30aac986de02f6cb26a5b4c905cefe8fdeea79665987b1070e7deeb2ee3e396' -or
    (Get-FileHash -LiteralPath $firstKill).Hash -ne '51d4909231f00fbe7296c753fed0987c0eaa9179629623885f5a03bdfe53c8c7') {
    throw 'Unexpected predecessor or helper checksum.'
}
Copy-Item -LiteralPath $helperSource, $predecessorSource, $minotarSource -Destination $work
$classpath = (Join-Path $work $helper) + ';' + (Join-Path $work $predecessor) + ';' + (Join-Path $work $minotar)
$archive = [IO.Compression.ZipFile]::OpenRead($firstKill)
try {
    [IO.Compression.ZipFileExtensions]::ExtractToFile(
        $archive.GetEntry('first-kill-1.0.95-payload/goldclaim-1.0.95.jar'), $old)
} finally { $archive.Dispose() }

New-Item -ItemType Directory -Path $payload, $tests | Out-Null
$hash = (Get-FileHash -LiteralPath $mod).Hash.ToLowerInvariant()
Copy-Item -LiteralPath $mod -Destination $payload
[IO.File]::WriteAllText((Join-Path $payload 'goldclaim.sha256'), "$hash`n", [Text.Encoding]::ASCII)
& javac --release 17 -implicit:none -cp $classpath -d $classes (Join-Path $PSScriptRoot 'HeraldMilestonesRestart.java')
if ($LASTEXITCODE) { throw 'Launcher compilation failed.' }
# Continuation lines need two spaces: the manifest parser strips one.
[IO.File]::WriteAllText($manifest, "Manifest-Version: 1.0`r`nMain-Class: HeraldMilestonesRestart`r`nClass-Path: $helper`r`n  $predecessor`r`n  $minotar`r`n  fabric-server-launch.jar`r`n`r`n", [Text.Encoding]::ASCII)
& jar --create --file $output --manifest $manifest -C $classes .
if ($LASTEXITCODE) { throw 'Launcher packaging failed.' }
& javac --release 17 -implicit:none -cp "$output;$classpath" -d $tests (Join-Path $PSScriptRoot 'HeraldMilestonesRestartTest.java')
if ($LASTEXITCODE) { throw 'Launcher test compilation failed.' }
& java -cp "$output;$classpath;$tests" HeraldMilestonesRestartTest (Join-Path $work 'fixture') $predecessorSource $minotarSource $old $hash
if ($LASTEXITCODE) { throw 'Packaged launcher test failed.' }
Get-FileHash -LiteralPath $mod, $output -Algorithm SHA256 | Format-List

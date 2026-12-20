param([Parameter(Mandatory = $true)][string]$WorkDirectory)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..\..')).Path
$work = (Resolve-Path -LiteralPath $WorkDirectory).Path
$helper = 'gangs-blood-moon-restart-1.0.81-r4.jar'
$previous = Join-Path $repo 'artifacts\gangs-rares-hall-of-fame-restart-1.0.94.jar'
$helperSource = Join-Path $repo "artifacts\$helper"
$classpath = Join-Path $work $helper
$classes = Join-Path $work 'classes'
$payload = Join-Path $classes 'first-kill-1.0.95-payload'
$tests = Join-Path $work 'tests'
$manifest = Join-Path $work 'MANIFEST.MF'
$output = Join-Path $work 'gangs-first-kill-restart-1.0.95.jar'
$mod = Join-Path $repo 'sources\goldclaim\build\libs\goldclaim-1.0.95.jar'
$old = Join-Path $work 'goldclaim-1.0.94.jar'
if ((Get-FileHash $helperSource).Hash -ne 'fd55007026e30a28def8211010ffd364fbbbaee8ccf1f4181dfaa260e6beec76' -or
    (Get-FileHash $previous).Hash -ne 'bd3501de559e75e5db23c9eb9d725bc8c0de707650084c4d42fa9eaf132348d6') {
    throw 'Unexpected predecessor or helper checksum.'
}
Copy-Item -LiteralPath $helperSource -Destination $classpath
$archive = [IO.Compression.ZipFile]::OpenRead($previous)
try {
    [IO.Compression.ZipFileExtensions]::ExtractToFile(
        $archive.GetEntry('rares-hof-1.0.94-payload/goldclaim-1.0.94.jar'), $old)
} finally { $archive.Dispose() }

New-Item -ItemType Directory -Path $payload, $tests | Out-Null
$hash = (Get-FileHash $mod).Hash.ToLowerInvariant()
Copy-Item -LiteralPath $mod -Destination $payload
[IO.File]::WriteAllText((Join-Path $payload 'goldclaim.sha256'), "$hash`n", [Text.Encoding]::ASCII)
& javac --release 17 -implicit:none -cp $classpath -d $classes (Join-Path $PSScriptRoot 'FirstKillRestart.java')
if ($LASTEXITCODE) { throw 'Launcher compilation failed.' }
[IO.File]::WriteAllText($manifest, "Manifest-Version: 1.0`r`nMain-Class: FirstKillRestart`r`nClass-Path: $helper`r`n  fabric-server-launch.jar`r`n`r`n", [Text.Encoding]::ASCII)
& jar --create --file $output --manifest $manifest -C $classes .
if ($LASTEXITCODE) { throw 'Launcher packaging failed.' }
& javac --release 17 -implicit:none -cp "$output;$classpath" -d $tests (Join-Path $PSScriptRoot 'FirstKillRestartTest.java')
if ($LASTEXITCODE) { throw 'Launcher test compilation failed.' }
& java -cp "$output;$tests" FirstKillRestartTest (Join-Path $work 'fixture') $old $hash
if ($LASTEXITCODE) { throw 'Packaged launcher test failed.' }
Get-FileHash -LiteralPath $mod, $output -Algorithm SHA256 | Format-List

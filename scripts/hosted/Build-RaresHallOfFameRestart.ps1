param(
    [Parameter(Mandatory = $true)][string]$WorkDirectory
)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..\..')).Path
$work = (Resolve-Path -LiteralPath $WorkDirectory).Path
$libs = Join-Path $repo 'sources\goldclaim\build\libs'
$campsite = 'gangs-campsite-restart-1.jar'
$hof = 'gangs-hall-of-fame-fix-restart-1.0.93.jar'
$helper = 'gangs-blood-moon-restart-1.0.81-r4.jar'
$release = 'gangs-rares-hall-of-fame-restart-1.0.94.jar'
$mod = Join-Path $libs 'goldclaim-1.0.94.jar'
$classes = Join-Path $work 'classes'
$payload = Join-Path $classes 'rares-hof-1.0.94-payload'
$tests = Join-Path $work 'tests'
$manifest = Join-Path $work 'MANIFEST.MF'
$output = Join-Path $work $release
$artifacts = Join-Path $repo 'artifacts'
$pinned = @{
    $campsite = '96F459E64EB30B5BC5CBDF1345EFE67825178AA19EB0384FFB90A372FFF8AC0A'
    $hof = '33A38087B6F4CF5DD0424103BD8146B03C617DBD1FD23B0494B4356CDF6709F1'
    $helper = 'FD55007026E30A28DEF8211010FFD364FBBBAEE8CCF1F4181DFAA260E6BEEC76'
}
foreach ($name in $pinned.Keys) {
    $file = Join-Path $artifacts $name
    if ((Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash -ne $pinned[$name]) { throw "Unexpected input: $file" }
    Copy-Item -LiteralPath $file -Destination $work
}
$classpath = "$work\$campsite;$work\$hof;$work\$helper"
$hash = (Get-FileHash -LiteralPath $mod -Algorithm SHA256).Hash.ToLowerInvariant()
New-Item -ItemType Directory -Path $payload, $tests | Out-Null
Copy-Item -LiteralPath $mod -Destination $payload
[IO.File]::WriteAllText((Join-Path $payload 'goldclaim.sha256'), "$hash`n", [Text.Encoding]::ASCII)
& javac --release 17 -implicit:none -cp $classpath -d $classes (Join-Path $PSScriptRoot 'RaresHallOfFameRestart.java')
if ($LASTEXITCODE -ne 0) { throw 'Launcher compilation failed' }
[IO.File]::WriteAllText($manifest, "Manifest-Version: 1.0`r`nMain-Class: RaresHallOfFameRestart`r`nClass-Path: $campsite`r`n  $hof`r`n  $helper`r`n  fabric-server-launch.jar`r`n`r`n", [Text.Encoding]::ASCII)
& jar --create --file $output --manifest $manifest -C $classes .
if ($LASTEXITCODE -ne 0) { throw 'Launcher packaging failed' }
& javac --release 17 -implicit:none -cp "$output;$classpath" -d $tests (Join-Path $PSScriptRoot 'RaresHallOfFameRestartTest.java')
if ($LASTEXITCODE -ne 0) { throw 'Launcher test compilation failed' }
$mimic = Join-Path $repo 'config\paxi\datapacks\gangs_fixes\data\artifacts\loot_tables\entities\mimic.json'
& java -cp "$output;$tests" RaresHallOfFameRestartTest (Join-Path $work 'fixture') (Join-Path $libs 'goldclaim-1.0.93.jar') (Join-Path $libs 'goldclaim-1.0.92.jar') $mimic $hash
if ($LASTEXITCODE -ne 0) { throw 'Packaged launcher test failed' }
Copy-Item -LiteralPath $output -Destination (Join-Path $artifacts $release)
Get-FileHash -LiteralPath $output -Algorithm SHA256

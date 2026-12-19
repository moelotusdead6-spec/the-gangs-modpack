param(
    [Parameter(Mandatory = $true)][string]$WorkDirectory,
    [Parameter(Mandatory = $true)][ValidatePattern('^[0-9a-fA-F]{64}$')][string]$GoldClaimSha256
)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..\..')).Path
$work = (Resolve-Path -LiteralPath $WorkDirectory).Path
$libs = Join-Path $repo 'sources\goldclaim\build\libs'
$mod = Join-Path $libs 'goldclaim-1.0.92.jar'
$helperName = 'gangs-blood-moon-restart-1.0.81-r4.jar'
$helper = Join-Path $repo "artifacts\$helperName"
$output = Join-Path $repo 'artifacts\gangs-hall-of-fame-restart-1.0.92.jar'
$classes = Join-Path $work 'classes'
$payload = Join-Path $classes 'hall-of-fame-1.0.92-payload'
if ((Test-Path -LiteralPath $output) -or (Test-Path -LiteralPath $classes)) { throw 'Build output already exists' }
if ((Get-FileHash -LiteralPath $mod -Algorithm SHA256).Hash -ne $GoldClaimSha256) { throw 'Unexpected GoldClaim payload' }
if ((Get-FileHash -LiteralPath $helper -Algorithm SHA256).Hash -ne 'FD55007026E30A28DEF8211010FFD364FBBBAEE8CCF1F4181DFAA260E6BEEC76') {
    throw 'Unexpected restart helper'
}
New-Item -ItemType Directory -Path $payload | Out-Null
Copy-Item -LiteralPath $mod -Destination $payload
$mimic = Join-Path $repo 'config\paxi\datapacks\gangs_fixes\data\artifacts\loot_tables\entities\mimic.json'
if ((Get-FileHash -LiteralPath $mimic -Algorithm SHA256).Hash -ne '3A1775F73BDB8DB8DD49B565142CFE2AB89F2541E2DE6402C74651EB1B4D3B0E') {
    throw 'Unexpected Mimic loot payload'
}
Copy-Item -LiteralPath $mimic -Destination $payload
[IO.File]::WriteAllText((Join-Path $payload 'goldclaim.sha256'), $GoldClaimSha256.ToLowerInvariant() + "`n", [Text.Encoding]::ASCII)
& javac --release 17 -implicit:none -cp $helper -d $classes (Join-Path $PSScriptRoot 'HallOfFameRestart.java') (Join-Path $PSScriptRoot 'HallOfFameRestartTest.java')
if ($LASTEXITCODE -ne 0) { throw 'Launcher compilation failed' }
$manifest = Join-Path $work 'MANIFEST.MF'
[IO.File]::WriteAllText($manifest, "Manifest-Version: 1.0`r`nMain-Class: HallOfFameRestart`r`nClass-Path: $helperName`r`n  fabric-server-launch.jar`r`n`r`n", [Text.Encoding]::ASCII)
$candidate = Join-Path $work 'gangs-hall-of-fame-restart-1.0.92.jar'
Copy-Item -LiteralPath $helper -Destination $work
& jar --create --file $candidate --manifest $manifest -C $classes 'HallOfFameRestart.class' -C $classes 'hall-of-fame-1.0.92-payload'
if ($LASTEXITCODE -ne 0) { throw 'Launcher packaging failed' }
$tests = Join-Path $work 'tests'
New-Item -ItemType Directory -Path $tests | Out-Null
Move-Item -LiteralPath (Join-Path $classes 'HallOfFameRestartTest.class') -Destination $tests
& java -cp "$candidate;$tests" HallOfFameRestartTest (Join-Path $work 'fixture') (Join-Path $libs 'goldclaim-1.0.90.jar') (Join-Path $libs 'goldclaim-1.0.91.jar') $GoldClaimSha256.ToLowerInvariant() $mimic
if ($LASTEXITCODE -ne 0) { throw 'Packaged launcher installation test failed' }
Copy-Item -LiteralPath $candidate -Destination $output
Get-FileHash -LiteralPath $output -Algorithm SHA256

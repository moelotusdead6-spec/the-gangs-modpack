param(
    [Parameter(Mandatory = $true)][string]$WorkDirectory,
    [Parameter(Mandatory = $true)][ValidatePattern('^[0-9a-fA-F]{64}$')][string]$GoldClaimSha256
)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..\..')).Path
$work = (Resolve-Path -LiteralPath $WorkDirectory).Path
$libs = Join-Path $repo 'sources\goldclaim\build\libs'
$mod = Join-Path $libs 'goldclaim-1.0.93.jar'
$helperName = 'gangs-blood-moon-restart-1.0.81-r4.jar'
$helper = Join-Path $repo "artifacts\$helperName"
$output = Join-Path $repo 'artifacts\gangs-hall-of-fame-fix-restart-1.0.93.jar'
$classes = Join-Path $work 'classes'
$payload = Join-Path $classes 'hall-of-fame-fix-1.0.93-payload'
if ((Test-Path -LiteralPath $output) -or (Test-Path -LiteralPath $classes)) { throw 'Build output already exists' }
if ((Get-FileHash -LiteralPath $mod -Algorithm SHA256).Hash -ne $GoldClaimSha256) { throw 'Unexpected GoldClaim payload' }
if ((Get-FileHash -LiteralPath $helper -Algorithm SHA256).Hash -ne 'FD55007026E30A28DEF8211010FFD364FBBBAEE8CCF1F4181DFAA260E6BEEC76') {
    throw 'Unexpected restart helper'
}
$old = Join-Path $libs 'goldclaim-1.0.92.jar'
if ((Get-FileHash -LiteralPath $old -Algorithm SHA256).Hash -ne 'A40209231628C2229857CB968897EE41F141DDA928697EB04F52B47D65B6C94F') {
    throw 'Unexpected GoldClaim 1.0.92 fixture'
}
$mimic = Join-Path $repo 'config\paxi\datapacks\gangs_fixes\data\artifacts\loot_tables\entities\mimic.json'
New-Item -ItemType Directory -Path $payload | Out-Null
Copy-Item -LiteralPath $mod -Destination $payload
[IO.File]::WriteAllText((Join-Path $payload 'goldclaim.sha256'), $GoldClaimSha256.ToLowerInvariant() + "`n", [Text.Encoding]::ASCII)
& javac --release 17 -implicit:none -cp $helper -d $classes (Join-Path $PSScriptRoot 'HallOfFameFixRestart.java') (Join-Path $PSScriptRoot 'HallOfFameFixRestartTest.java')
if ($LASTEXITCODE -ne 0) { throw 'Launcher compilation failed' }
$manifest = Join-Path $work 'MANIFEST.MF'
[IO.File]::WriteAllText($manifest, "Manifest-Version: 1.0`r`nMain-Class: HallOfFameFixRestart`r`nClass-Path: $helperName`r`n  fabric-server-launch.jar`r`n`r`n", [Text.Encoding]::ASCII)
$candidate = Join-Path $work 'gangs-hall-of-fame-fix-restart-1.0.93.jar'
Copy-Item -LiteralPath $helper -Destination $work
& jar --create --file $candidate --manifest $manifest -C $classes 'HallOfFameFixRestart.class' -C $classes 'hall-of-fame-fix-1.0.93-payload'
if ($LASTEXITCODE -ne 0) { throw 'Launcher packaging failed' }
$tests = Join-Path $work 'tests'
New-Item -ItemType Directory -Path $tests | Out-Null
Move-Item -LiteralPath (Join-Path $classes 'HallOfFameFixRestartTest.class') -Destination $tests
& java -cp "$candidate;$tests" HallOfFameFixRestartTest (Join-Path $work 'fixture') (Join-Path $libs 'goldclaim-1.0.91.jar') $old $GoldClaimSha256.ToLowerInvariant() $mimic
if ($LASTEXITCODE -ne 0) { throw 'Packaged launcher installation test failed' }
Copy-Item -LiteralPath $candidate -Destination $output
Get-FileHash -LiteralPath $output -Algorithm SHA256

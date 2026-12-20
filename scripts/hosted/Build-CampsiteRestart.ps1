param(
    [Parameter(Mandatory = $true)][string]$WorkDirectory
)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..\..')).Path
$work = (Resolve-Path -LiteralPath $WorkDirectory).Path
$libs = Join-Path $repo 'sources\goldclaim\build\libs'
$predecessorName = 'gangs-hall-of-fame-fix-restart-1.0.93.jar'
$helperName = 'gangs-blood-moon-restart-1.0.81-r4.jar'
$predecessor = Join-Path $repo "artifacts\$predecessorName"
$helper = Join-Path $repo "artifacts\$helperName"
$output = Join-Path $repo 'artifacts\gangs-campsite-restart-1.jar'
$classes = Join-Path $work 'classes'
$payload = Join-Path $classes 'campsite-loot-1-payload'
$loot = Join-Path $repo 'config\paxi\datapacks\gangs_fixes\data\artifacts\loot_tables'
if ((Test-Path -LiteralPath $output) -or (Test-Path -LiteralPath $classes)) { throw 'Build output already exists' }
$pinned = @{
    $predecessor = '33A38087B6F4CF5DD0424103BD8146B03C617DBD1FD23B0494B4356CDF6709F1'
    $helper = 'FD55007026E30A28DEF8211010FFD364FBBBAEE8CCF1F4181DFAA260E6BEEC76'
    (Join-Path $loot 'chests\campsite_chest.json') = 'C3804A33529A28F6778F0694AE98DA11805AAB38CE2664884C0F71EB7F7745EE'
    (Join-Path $loot 'chests\campsite_barrel.json') = 'C6E148A7D5323678AC3DD47E1B4462814BB9C39831F393EC8126F529ECC73E85'
    (Join-Path $loot 'entities\mimic.json') = '3A1775F73BDB8DB8DD49B565142CFE2AB89F2541E2DE6402C74651EB1B4D3B0E'
    (Join-Path $libs 'goldclaim-1.0.91.jar') = 'A3A8C3EC0D2AE6E74DFD6FB1ED8CE31993716D35E6D572121E500B8DD11931AF'
    (Join-Path $libs 'goldclaim-1.0.92.jar') = 'A40209231628C2229857CB968897EE41F141DDA928697EB04F52B47D65B6C94F'
    (Join-Path $libs 'goldclaim-1.0.93.jar') = '424CC7F9646132A8EAC319A70BEEC2C568B33BA392EB2C00E61931490E9B7C33'
}
foreach ($file in $pinned.Keys) {
    if ((Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash -ne $pinned[$file]) { throw "Unexpected input: $file" }
}
New-Item -ItemType Directory -Path $payload | Out-Null
Copy-Item -LiteralPath (Join-Path $loot 'chests\campsite_chest.json'), (Join-Path $loot 'chests\campsite_barrel.json') -Destination $payload
& javac --release 17 -implicit:none -cp "$predecessor;$helper" -d $classes (Join-Path $PSScriptRoot 'CampsiteRestart.java') (Join-Path $PSScriptRoot 'CampsiteRestartTest.java')
if ($LASTEXITCODE -ne 0) { throw 'Launcher compilation failed' }
$manifest = Join-Path $work 'MANIFEST.MF'
[IO.File]::WriteAllText($manifest, "Manifest-Version: 1.0`r`nMain-Class: CampsiteRestart`r`nClass-Path: $predecessorName`r`n  $helperName`r`n  fabric-server-launch.jar`r`n`r`n", [Text.Encoding]::ASCII)
$candidate = Join-Path $work 'gangs-campsite-restart-1.jar'
Copy-Item -LiteralPath $predecessor, $helper -Destination $work
& jar --create --file $candidate --manifest $manifest -C $classes 'CampsiteRestart.class' -C $classes 'campsite-loot-1-payload'
if ($LASTEXITCODE -ne 0) { throw 'Launcher packaging failed' }
$tests = Join-Path $work 'tests'
New-Item -ItemType Directory -Path $tests | Out-Null
Move-Item -LiteralPath (Join-Path $classes 'CampsiteRestartTest.class') -Destination $tests
& java -cp "$candidate;$tests" CampsiteRestartTest (Join-Path $work 'fixture') (Join-Path $libs 'goldclaim-1.0.91.jar') (Join-Path $libs 'goldclaim-1.0.92.jar') (Join-Path $libs 'goldclaim-1.0.93.jar') (Join-Path $loot 'entities\mimic.json')
if ($LASTEXITCODE -ne 0) { throw 'Packaged launcher installation test failed' }
Copy-Item -LiteralPath $candidate -Destination $output
Get-FileHash -LiteralPath $output -Algorithm SHA256

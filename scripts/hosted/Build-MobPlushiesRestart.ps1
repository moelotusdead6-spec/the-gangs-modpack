[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$PlushieJar,
    [Parameter(Mandatory = $true)]
    [string]$BuildDirectory
)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..\..')).Path
if (Test-Path -LiteralPath $BuildDirectory) { throw 'Build directory must not already exist.' }
$output = Join-Path $repo 'artifacts\gangs-mob-plushies-restart-1.0.14.jar'
if (Test-Path -LiteralPath $output) { throw "Refusing to overwrite: $output" }
$names = @(
    'gangs-armor-persistence-restart-1.0.0.jar',
    'gangs-armor-visibility-fix-restart-1.0.0.jar',
    'gangs-armor-mounts-compat-restart-1.0.0.jar',
    'gangs-armor-claims-restart-1.0.1.jar',
    'gangs-event-loot-restart-1.0.0.jar',
    'gangs-plushie-shop-config-restart-1.0.0.jar',
    'gangs-neon-shop-restart-1.0.0.jar',
    'gangs-display-case-fix-restart-1.0.1.jar',
    'gangs-display-case-restart-1.0.0.jar',
    'gangs-hub-border-sync-restart-1.0.85.jar',
    'gangs-hub-collision-restart-1.0.0.jar',
    'gangs-neon-rotation-restart-1.0.83.jar',
    'gangs-blood-moon-restart-1.0.81-r4.jar'
)
$paths = @($names | ForEach-Object { Join-Path $repo "artifacts\$_" })
if ((Get-FileHash -LiteralPath $paths[0] -Algorithm SHA256).Hash -ine
        '4d1295a20d266774ba8c02b45cb7329112d4bca0b32651250b1fbfa8fca2820f') {
    throw 'Unexpected armour persistence predecessor hash.'
}
$classes = Join-Path $BuildDirectory 'classes'
$tests = Join-Path $BuildDirectory 'tests'
$payload = Join-Path $classes 'mob-plushies-1.0.14-payload'
New-Item -ItemType Directory -Path $payload, $tests -Force | Out-Null
foreach ($path in $paths) { Copy-Item -LiteralPath $path -Destination $BuildDirectory }
$rules = Join-Path $repo 'config\gangsplushies\rules.json'
Copy-Item -LiteralPath $PlushieJar -Destination (Join-Path $payload 'gangsplushies.jar')
Copy-Item -LiteralPath $rules -Destination (Join-Path $payload 'rules.json')
$cp = $paths -join ';'
& javac --release 17 -cp $cp -d $classes (Join-Path $PSScriptRoot 'MobPlushiesRestart.java')
if ($LASTEXITCODE -ne 0) { throw 'Mob plushie launcher compilation failed.' }
$manifest = Join-Path $BuildDirectory 'MANIFEST.MF'
$lines = "Manifest-Version: 1.0`r`nMain-Class: MobPlushiesRestart`r`nClass-Path: fabric-server-launch.jar`r`n"
foreach ($name in $names) { $lines += "  $name`r`n" }
[IO.File]::WriteAllText($manifest, ($lines + "`r`n"), [Text.Encoding]::ASCII)
$candidate = Join-Path $BuildDirectory 'candidate.jar'
& jar --create --file $candidate --manifest $manifest -C $classes .
if ($LASTEXITCODE -ne 0) { throw 'Mob plushie launcher packaging failed.' }
& javac --release 17 -cp "$candidate;$cp" -d $tests `
    (Join-Path $PSScriptRoot 'ArmorClaimsPendingTest.java') `
    (Join-Path $PSScriptRoot 'MobPlushiesRestartTest.java')
if ($LASTEXITCODE -ne 0) { throw 'Mob plushie launcher test compilation failed.' }
$eventOriginal = Join-Path $BuildDirectory 'reward-original.json'
& $env:ComSpec /c "git -C `"$repo`" show 43578807f5b838ee64b82307003e1db1880e7f18:config/paxi/datapacks/gangs_kits/data/gangs/loot_tables/events/reward.json > `"$eventOriginal`""
if ($LASTEXITCODE -ne 0) { throw 'Cannot extract original event fixture.' }
$fixture = Join-Path $BuildDirectory 'pending-fixture'
& java -cp "$tests;$candidate;$cp" ArmorClaimsPendingTest $fixture `
    $eventOriginal (Join-Path $repo 'artifacts\neon-wall-wonders-gwbzt3mk.jar') `
    (Join-Path $env:USERPROFILE 'Downloads\neon-wall-wonders-gwbzt3mk(1).jar') `
    (Join-Path $repo 'artifacts\gang-shop-ozsoihjx.jar') `
    (Join-Path $env:USERPROFILE 'Downloads\gang-shop-ozsoihjx(8).jar') `
    (Join-Path $repo 'artifacts\gangsplushies-1.0.11-base-preview.jar') `
    (Join-Path $repo 'sources\goldclaim\build\libs\goldclaim-1.0.85.jar') `
    (Join-Path $repo 'artifacts\gangscosmetics-2.0.2.jar')
if ($LASTEXITCODE -ne 0) { throw 'Pending chain regression failed.' }
& java -cp "$tests;$candidate;$cp" MobPlushiesRestartTest $fixture $PlushieJar $rules
if ($LASTEXITCODE -ne 0) { throw 'Mob plushie launcher regression failed.' }
Copy-Item -LiteralPath $candidate -Destination $output
Get-FileHash -LiteralPath $output -Algorithm SHA256

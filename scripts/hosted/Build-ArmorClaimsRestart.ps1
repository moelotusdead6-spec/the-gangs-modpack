$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..\..')).Path
$names = @(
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
$hashes = @(
    'e526d443d760632066d8939688d90f9fd8c596faae15109474444f6e95165b99',
    'be4ed37a4867212a2702b25e8fa228c54408a77c91294267170096d6625475af',
    '8b8cd7998bd23dab0a8e2b5056786ce8bd2c1f7be89f7c9a8e13c31eea9c4ecb',
    '459c325fc50c1f22d922ff6a9d5fd8c6f803aea3fc624cf3b0031b0554419cd8',
    '11c6042c89e0d6df945f072612cfa03bc3677e7e900b39663261d0dd8406f839',
    '50fd6e61a9d2de6ebc725d0f2d9416fbdfdd26fdcad7a11e2a0ce5d4f4a7fe00',
    'b3e774ca7dce63916ea51d8090cec8e21e31b2228d061998323454806865f220',
    '39b746f9368468af88241eda5c81edf84ab25a8cdf4dc147b20cb00ef8ec0b17',
    'fd55007026e30a28def8211010ffd364fbbbaee8ccf1f4181dfaa260e6beec76'
)
$paths = @($names | ForEach-Object { Join-Path (Join-Path $repo 'artifacts') $_ })
for ($i = 0; $i -lt $paths.Count; $i++) {
    if ((Get-FileHash -LiteralPath $paths[$i] -Algorithm SHA256).Hash.ToLowerInvariant() -ne $hashes[$i]) {
        throw "Unexpected restart-chain launcher hash: $($paths[$i])"
    }
}
$output = Join-Path $repo 'artifacts\gangs-armor-claims-restart-1.0.1.jar'
if (Test-Path -LiteralPath $output) { throw "Refusing to overwrite: $output" }
$build = Join-Path ([IO.Path]::GetTempPath()) ('armor-claims-' + [Guid]::NewGuid().ToString('N'))
$classes = Join-Path $build 'classes'
$tests = Join-Path $build 'tests'
$payload = Join-Path $classes 'armor-claims-1.0.1-payload'
$cp = $paths -join ';'
try {
    New-Item -ItemType Directory -Path $payload, $tests -Force | Out-Null
    foreach ($name in @('goldclaim-1.0.87.jar', 'gangscosmetics-2.0.3.jar')) {
        Copy-Item -LiteralPath (Join-Path (Join-Path $repo 'artifacts') $name) -Destination (Join-Path $payload $name)
    }
    Copy-Item -LiteralPath (Join-Path $repo 'config\gangsplushies\rules.json') -Destination (Join-Path $payload 'event-plushie-rules.json')
    & javac --release 17 -cp $cp -d $classes (Join-Path $PSScriptRoot 'ArmorClaimsRestart.java')
    if ($LASTEXITCODE -ne 0) { throw 'Armour/claims restart compilation failed.' }
    $manifest = Join-Path $build 'MANIFEST.MF'
    $lines = "Manifest-Version: 1.0`r`nMain-Class: ArmorClaimsRestart`r`nClass-Path: fabric-server-launch.jar`r`n"
    foreach ($name in $names) { $lines += "  $name`r`n" }
    [IO.File]::WriteAllText($manifest, ($lines + "`r`n"), [Text.Encoding]::ASCII)
    $candidate = Join-Path $build 'candidate.jar'
    & jar --create --file $candidate --manifest $manifest -C $classes .
    if ($LASTEXITCODE -ne 0) { throw 'Armour/claims restart packaging failed.' }
    & javac --release 17 -cp "$candidate;$cp" -d $tests `
        (Join-Path $PSScriptRoot 'ArmorClaimsRestartTest.java') `
        (Join-Path $PSScriptRoot 'ArmorClaimsPendingTest.java')
    if ($LASTEXITCODE -ne 0) { throw 'Armour/claims restart test compilation failed.' }
    & java -cp "$tests;$candidate;$cp" ArmorClaimsRestartTest (Join-Path $build 'fixture') `
        (Join-Path $repo 'sources\goldclaim\build\libs\goldclaim-1.0.85.jar') `
        (Join-Path $repo 'artifacts\gangscosmetics-2.0.2.jar')
    if ($LASTEXITCODE -ne 0) { throw 'Armour/claims restart tests failed.' }
    $eventOriginal = Join-Path $build 'reward-original.json'
    & $env:ComSpec /c "git -C `"$repo`" show HEAD:config/paxi/datapacks/gangs_kits/data/gangs/loot_tables/events/reward.json > `"$eventOriginal`""
    if ($LASTEXITCODE -ne 0) { throw 'Cannot extract original event fixture.' }
    & java -cp "$tests;$candidate;$cp" ArmorClaimsPendingTest (Join-Path $build 'pending-fixture') `
        $eventOriginal (Join-Path $repo 'artifacts\neon-wall-wonders-gwbzt3mk.jar') `
        (Join-Path $env:USERPROFILE 'Downloads\neon-wall-wonders-gwbzt3mk(1).jar') `
        (Join-Path $repo 'artifacts\gang-shop-ozsoihjx.jar') `
        (Join-Path $env:USERPROFILE 'Downloads\gang-shop-ozsoihjx(8).jar') `
        (Join-Path $repo 'artifacts\gangsplushies-1.0.11-base-preview.jar') `
        (Join-Path $repo 'sources\goldclaim\build\libs\goldclaim-1.0.85.jar') `
        (Join-Path $repo 'artifacts\gangscosmetics-2.0.2.jar')
    if ($LASTEXITCODE -ne 0) { throw 'Unified pending-chain tests failed.' }
    Copy-Item -LiteralPath $candidate -Destination $output
    Get-FileHash -LiteralPath $output -Algorithm SHA256
} finally {
    if (Test-Path -LiteralPath $build) { Remove-Item -LiteralPath $build -Recurse -Force }
}

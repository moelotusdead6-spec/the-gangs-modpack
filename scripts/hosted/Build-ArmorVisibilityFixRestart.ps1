$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..\..')).Path
$output = Join-Path $repo 'artifacts\gangs-armor-visibility-fix-restart-1.0.0.jar'
if (Test-Path -LiteralPath $output) { throw "Refusing to overwrite: $output" }
$names = @(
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
if ((Get-FileHash -LiteralPath $paths[0] -Algorithm SHA256).Hash.ToLowerInvariant() -ne
        '03da44d54fea012d45e374de03de3ca28395edd5cda9638fdc5364a33dfb7d58') {
    throw 'Unexpected Mounts recovery predecessor hash.'
}
if ((Get-FileHash -LiteralPath $paths[1] -Algorithm SHA256).Hash.ToLowerInvariant() -ne
        '904cf3e662bbd7d64970c513901d89aa51dc12733195a3bf7829537133abb03c') {
    throw 'Unexpected armour/claims predecessor hash.'
}
$loaderDir = Join-Path $env:USERPROFILE '.gradle\caches\modules-2\files-2.1\net.fabricmc\fabric-loader\0.19.3'
$loaders = @(Get-ChildItem -LiteralPath $loaderDir -Recurse -File -Filter 'fabric-loader-0.19.3.jar')
if ($loaders.Count -ne 1) { throw 'Expected one cached production Fabric Loader 0.19.3 jar.' }
$loader = $loaders[0].FullName
$build = Join-Path ([IO.Path]::GetTempPath()) ('armor-visibility-' + [Guid]::NewGuid().ToString('N'))
$classes = Join-Path $build 'classes'
$tests = Join-Path $build 'tests'
$payload = Join-Path $classes 'armor-visibility-fix-1.0.0-payload'
$cp = $paths -join ';'
try {
    New-Item -ItemType Directory -Path $payload, $tests -Force | Out-Null
    foreach ($path in $paths) { Copy-Item -LiteralPath $path -Destination $build }
    Copy-Item -LiteralPath (Join-Path $repo 'artifacts\gangscosmetics-2.0.4.jar') -Destination $payload
    Copy-Item -LiteralPath (Join-Path $repo 'artifacts\gangsmounts-1.0.5.jar') -Destination $payload
    & javac --release 17 -cp $cp -d $classes (Join-Path $PSScriptRoot 'ArmorVisibilityFixRestart.java')
    if ($LASTEXITCODE -ne 0) { throw 'Armour visibility launcher compilation failed.' }
    $manifest = Join-Path $build 'MANIFEST.MF'
    $lines = "Manifest-Version: 1.0`r`nMain-Class: ArmorVisibilityFixRestart`r`nClass-Path: gangs-armor-mounts-compat-restart-1.0.0.jar`r`n"
    foreach ($name in $names | Select-Object -Skip 1) { $lines += "  $name`r`n" }
    [IO.File]::WriteAllText($manifest, ($lines + "`r`n"), [Text.Encoding]::ASCII)
    $candidate = Join-Path $build 'candidate.jar'
    & jar --create --file $candidate --manifest $manifest -C $classes .
    if ($LASTEXITCODE -ne 0) { throw 'Armour visibility launcher packaging failed.' }
    & javac --release 17 -cp "$candidate;$cp;$loader" -d $tests (Join-Path $PSScriptRoot 'ArmorVisibilityFixRestartTest.java')
    if ($LASTEXITCODE -ne 0) { throw 'Armour visibility test compilation failed.' }
    & java -cp "$tests;$candidate;$cp;$loader" ArmorVisibilityFixRestartTest (Join-Path $build 'fixture') `
        (Join-Path $repo 'sources\goldclaim\build\libs\goldclaim-1.0.85.jar') `
        (Join-Path $repo 'artifacts\gangscosmetics-2.0.2.jar') `
        (Join-Path $repo 'artifacts\gangsmounts-1.0.3.jar') `
        (Join-Path $repo 'artifacts\goldclaim-1.0.87.jar') `
        (Join-Path $repo 'artifacts\gangscosmetics-2.0.3.jar') `
        (Join-Path $repo 'artifacts\gangsmounts-1.0.4.jar')
    if ($LASTEXITCODE -ne 0) { throw 'Armour visibility launcher tests failed.' }
    Copy-Item -LiteralPath $candidate -Destination $output
    Get-FileHash -LiteralPath $output -Algorithm SHA256
} finally {
    if (Test-Path -LiteralPath $build) { Remove-Item -LiteralPath $build -Recurse -Force }
}

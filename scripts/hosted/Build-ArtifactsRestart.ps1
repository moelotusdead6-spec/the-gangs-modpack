param(
    [Parameter(Mandatory = $true)][string]$KitsHttpLauncher,
    [Parameter(Mandatory = $true)][string]$WorkDirectory
)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..\..')).Path
$kitsHttp = (Resolve-Path -LiteralPath $KitsHttpLauncher).Path
$work = (Resolve-Path -LiteralPath $WorkDirectory).Path
$output = Join-Path $repo 'artifacts\gangs-artifacts-restart-1.0.0.jar'
if (Test-Path -LiteralPath $output) { throw "Refusing to overwrite: $output" }
if ((Get-FileHash -LiteralPath $kitsHttp -Algorithm SHA256).Hash -ne '48c3525eb84558bdf92a6ca290c0e3d4fb21977ef850167fcebb8878eee5cd18') { throw 'Unexpected kits HTTP launcher' }
$countdown = Join-Path $repo 'artifacts\gangs-kits-countdown-restart-1.0.90.jar'
if ((Get-FileHash -LiteralPath $countdown -Algorithm SHA256).Hash -ne '1cd777cba0d56e798342997c18da133d4e778a62510dcf9ae3a5d2efe2bc0007') { throw 'Unexpected kits countdown launcher' }
$names = @(
    'gangs-mob-plushies-restart-1.0.15.jar',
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
# Same class resolution order as the kits countdown launcher.
$jars = @($countdown, $kitsHttp) + @($names | ForEach-Object { (Resolve-Path -LiteralPath (Join-Path $repo "artifacts\$_")).Path })
$classes = Join-Path $work 'classes'
if (Test-Path -LiteralPath $classes) { throw "Build directory already exists: $classes" }
New-Item -ItemType Directory -Path $classes | Out-Null
$classpath = (@($classes) + $jars) -join ';'
& javac --release 17 -implicit:none -cp $classpath -d $classes (Join-Path $PSScriptRoot 'ArtifactsRestart.java') (Join-Path $PSScriptRoot 'ArtifactsRestartTest.java')
if ($LASTEXITCODE -ne 0) { throw 'Launcher compilation failed' }
& java -cp $classpath ArtifactsRestartTest $repo (Join-Path $work 'fixture')
if ($LASTEXITCODE -ne 0) { throw 'Launcher verification test failed' }
$manifest = "Manifest-Version: 1.0`r`nMain-Class: ArtifactsRestart`r`nClass-Path: fabric-server-launch.jar`r`n  gangs-kits-countdown-restart-1.0.90.jar`r`n  gangs-kits-http-restart-1.0.89.jar`r`n"
foreach ($name in $names) { $manifest += "  $name`r`n" }
$manifest += "`r`n"
$manifestPath = Join-Path $work 'MANIFEST.MF'
[IO.File]::WriteAllText($manifestPath, $manifest, [Text.Encoding]::ASCII)
& jar --create --file $output --manifest $manifestPath -C $classes 'ArtifactsRestart.class'
if ($LASTEXITCODE -ne 0) { throw 'Launcher packaging failed' }
& java -cp ((@($output, $classes) + $jars) -join ';') ArtifactsRestartTest $repo (Join-Path $work 'packaged-fixture')
if ($LASTEXITCODE -ne 0) { throw 'Packaged launcher verification test failed' }
Get-FileHash -LiteralPath $output -Algorithm SHA256

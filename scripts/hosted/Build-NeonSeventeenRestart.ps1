$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..\..')).Path
$new = Join-Path $env:USERPROFILE 'Downloads\neon-wall-wonders-gwbzt3mk(1).jar'
$old = Join-Path $repo 'artifacts\neon-wall-wonders-gwbzt3mk.jar'
$newGui = Join-Path $env:USERPROFILE 'Downloads\gang-shop-ozsoihjx(8).jar'
$oldGui = Join-Path $repo 'artifacts\gang-shop-ozsoihjx.jar'
$fix = Join-Path $repo 'artifacts\gangs-display-case-fix-restart-1.0.1.jar'
$display = Join-Path $repo 'artifacts\gangs-display-case-restart-1.0.0.jar'
$sync = Join-Path $repo 'artifacts\gangs-hub-border-sync-restart-1.0.85.jar'
$collision = Join-Path $repo 'artifacts\gangs-hub-collision-restart-1.0.0.jar'
$neon = Join-Path $repo 'artifacts\gangs-neon-rotation-restart-1.0.83.jar'
$recovery = Join-Path $repo 'artifacts\gangs-blood-moon-restart-1.0.81-r4.jar'
$output = Join-Path $repo 'artifacts\gangs-neon-shop-restart-1.0.0.jar'
if (Test-Path -LiteralPath $output) { throw "Refusing to overwrite: $output" }
foreach ($check in @(
    @($new, 'eb805fc2e5f399f12c0a0c61f5b7c30628dd591e5416c008692b5c964373c7f4'),
    @($old, '0c9fcc4a8d8468b477f11214efdf8220bfd3e3402b7d56478caeda84efc26f29'),
    @($newGui, '0244c750a85396b3648ec25f6496d1b9693895a92e89bf0986a64b1a23f56261'),
    @($oldGui, '4a172b39340c3b6a7db61f91bda866f4d4ba0424d77e7305cf1d37f08c96c897'),
    @($fix, '459c325fc50c1f22d922ff6a9d5fd8c6f803aea3fc624cf3b0031b0554419cd8'),
    @($display, '11c6042c89e0d6df945f072612cfa03bc3677e7e900b39663261d0dd8406f839'),
    @($sync, '50fd6e61a9d2de6ebc725d0f2d9416fbdfdd26fdcad7a11e2a0ce5d4f4a7fe00'),
    @($collision, 'b3e774ca7dce63916ea51d8090cec8e21e31b2228d061998323454806865f220'),
    @($neon, '39b746f9368468af88241eda5c81edf84ab25a8cdf4dc147b20cb00ef8ec0b17'),
    @($recovery, 'fd55007026e30a28def8211010ffd364fbbbaee8ccf1f4181dfaa260e6beec76')
)) {
    if ((Get-FileHash -LiteralPath $check[0] -Algorithm SHA256).Hash.ToLowerInvariant() -ne $check[1]) {
        throw "Unexpected SHA-256: $($check[0])"
    }
}
$build = Join-Path ([IO.Path]::GetTempPath()) ('neon-17-' + [Guid]::NewGuid().ToString('N'))
$classes = Join-Path $build 'classes'
$tests = Join-Path $build 'tests'
$cp = "$fix;$display;$sync;$collision;$neon;$recovery"
try {
    New-Item -ItemType Directory -Path $classes, $tests -Force | Out-Null
    & javac --release 17 -cp $cp -d $classes (Join-Path $PSScriptRoot 'NeonSeventeenRestart.java') (Join-Path $PSScriptRoot 'ClaimTrustRestart.java')
    if ($LASTEXITCODE -ne 0) { throw 'Launcher compilation failed.' }
    $manifest = Join-Path $build 'MANIFEST.MF'
    [IO.File]::WriteAllText($manifest,
        "Manifest-Version: 1.0`r`nMain-Class: NeonSeventeenRestart`r`n" +
        "Class-Path: fabric-server-launch.jar`r`n  gangs-display-case-fix-restart-1.0.1.jar`r`n" +
        "  gangs-display-case-restart-1.0.0.jar`r`n  gangs-hub-border-sync-restart-1.0.85.jar`r`n" +
        "  gangs-hub-collision-restart-1.0.0.jar`r`n  gangs-neon-rotation-restart-1.0.83.jar`r`n" +
        "  gangs-blood-moon-restart-1.0.81-r4.jar`r`n`r`n",
        [Text.Encoding]::ASCII)
    $candidate = Join-Path $build 'candidate.jar'
    & jar --create --file $candidate --manifest $manifest -C $classes .
    if ($LASTEXITCODE -ne 0) { throw 'Launcher packaging failed.' }
    & javac --release 17 -cp "$candidate;$cp" -d $tests (Join-Path $PSScriptRoot 'NeonSeventeenRestartTest.java')
    if ($LASTEXITCODE -ne 0) { throw 'Launcher test compilation failed.' }
    & java -cp "$tests;$candidate;$cp" NeonSeventeenRestartTest (Join-Path $build 'fixture') $old $new $oldGui $newGui
    if ($LASTEXITCODE -ne 0) { throw 'Launcher tests failed.' }
    Copy-Item -LiteralPath $candidate -Destination $output
    Get-FileHash -LiteralPath $output -Algorithm SHA256
} finally {
    if (Test-Path -LiteralPath $build) { Remove-Item -LiteralPath $build -Recurse -Force }
}

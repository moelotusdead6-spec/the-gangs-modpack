[CmdletBinding()]
param([switch]$Check)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem

$repo = Split-Path -Parent $PSScriptRoot
$namespace = 'neon-wall-wonders-gwbzt3mk'
$pack = Join-Path $repo 'config\paxi\resourcepacks\gangs_neon_icons'
$jar = Join-Path $repo "artifacts\neon-17\$namespace.jar"
$metadata = Get-Content (Join-Path $repo 'mods\neon-wall-wonders.pw.toml') -Raw
$pin = [regex]::Match($metadata, '(?m)^hash = "([a-f0-9]{64})"$').Groups[1].Value
if ((Get-FileHash $jar -Algorithm SHA256).Hash -ne $pin) {
    throw 'Neon Wall Wonders jar does not match its Packwiz checksum.'
}

function Read-Model($Entry) {
    $reader = [IO.StreamReader]::new($Entry.Open())
    try { $reader.ReadToEnd() | ConvertFrom-Json } finally { $reader.Dispose() }
}

$models = @{}
$archive = [IO.Compression.ZipFile]::OpenRead($jar)
try {
    foreach ($entry in $archive.Entries) {
        if ($entry.FullName -cnotmatch "^assets/$namespace/models/item/neon_[a-z0-9_]+\.json$") { continue }
        $item = Read-Model $entry
        if ($item.PSObject.Properties.Count -ne 1 -or $item.parent -cnotlike "${namespace}:block/*") {
            throw "Unexpected item model: $($entry.FullName)"
        }

        $parent = $item.parent
        $visited = @{}
        do {
            if ($parent -cnotlike "${namespace}:block/*" -or $visited.ContainsKey($parent)) {
                throw "Cannot resolve sign geometry: $($entry.FullName)"
            }
            $visited.Add($parent, $true)
            $block = Read-Model ($archive.GetEntry("assets/$namespace/models/$($parent.Split(':')[1]).json"))
            $parent = $block.parent
        } until ($block.elements)

        # A centered 48x48 south face at 5/16 scale occupies 15x15 GUI pixels.
        $face = $block.elements[0]
        if (@($block.elements).Count -ne 1 -or $face.rotation -or !$face.faces.south `
                -or ($face.from -join ',') -ne '-16,-16,15' -or ($face.to -join ',') -ne '32,32,16') {
            throw "Sign geometry no longer fits the shared GUI transform: $($entry.FullName)"
        }
        $model = @"
{
  "parent": "$($item.parent)",
  "display": {
    "gui": {
      "rotation": [0, 0, 0],
      "scale": [0.3125, 0.3125, 0.3125]
    }
  }
}
"@
        $models.Add($entry.FullName, $model.Replace("`r`n", "`n") + "`n")
    }
} finally { $archive.Dispose() }

if ($models.Count -eq 0) { throw 'No Neon Wall Wonders sign models found.' }
$assets = Join-Path $pack 'assets'
if ($Check -and @(Get-ChildItem $assets -Recurse -File).Count -ne $models.Count) {
    throw 'The client override pack must contain exactly one model per sign and no other assets.'
}
foreach ($relative in $models.Keys) {
    $path = Join-Path $pack $relative.Replace('/', '\')
    if ($Check) {
        if ([IO.File]::ReadAllText($path) -cne $models[$relative]) { throw "Stale GUI model: $relative" }
    } else {
        [void][IO.Directory]::CreateDirectory((Split-Path -Parent $path))
        [IO.File]::WriteAllText($path, $models[$relative])
    }
}
Write-Host "Checked sign geometry and $(if ($Check) {'validated'} else {'generated'}) $($models.Count) GUI models."

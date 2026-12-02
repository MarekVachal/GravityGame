[CmdletBinding()]
param(
    [string] $Image
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression
if (-not $Image) {
    $Image = Join-Path $PSScriptRoot '..\..\desktopApp\build\compose\binaries\main\app\GravityGame'
}
$root = (Resolve-Path -LiteralPath $Image).Path
foreach ($required in 'GravityGame.exe', 'runtime\bin\server\jvm.dll', 'app\GravityGame.cfg') {
    if (-not [IO.File]::Exists((Join-Path $root $required))) { throw "Missing $required" }
}

# Report paths only. Never print matched credential text.
$blockedPath = '(?i)(^|[/\\!])(\.git|\.idea|\.env(?:\..*)?|service[-_]account[^/\\!]*\.json|google-services\.json|local\.properties|gradle\.properties|sentry\.properties|\.sentryclirc|config\.vdf|loginusers\.vdf|ssfn\d+|[^/\\!]+\.(?:jks|keystore|p12|pfx|pem|key|kt|kts|java))($|[/\\!])'
$secret = '(?i)-----BEGIN (?:[A-Z0-9 ]+ )?PRIVATE KEY-----|"type"\s*:\s*"service_account"|"private_key"\s*:|(?:sentry_auth_token|auth\.token|storePassword|keyPassword|steam_password)\s*[:=]\s*\S|sntrys_[A-Za-z0-9_=-]{12,}'
$issues = [Collections.Generic.HashSet[string]]::new()
$counts = @{ files = 0; archives = 0; entries = 0; skiko = 0 }

function Inspect-Item([string] $name, [IO.Stream] $stream) {
    if ($name -match $blockedPath) { [void] $issues.Add($name) }
    if ($name -match '(?i)skiko[^/\\!]*\.dll$') { $counts.skiko++ }
    if ($name -match '(?i)\.(jar|zip|aar|apk|war)$') {
        $counts.archives++
        $archive = [IO.Compression.ZipArchive]::new($stream, [IO.Compression.ZipArchiveMode]::Read, $true)
        try {
            foreach ($entry in $archive.Entries) {
                if (-not $entry.Name) { continue }
                $counts.entries++
                $child = $entry.Open()
                try { Inspect-Item "$name!/$($entry.FullName)" $child }
                finally { $child.Dispose() }
            }
        } finally { $archive.Dispose() }
    } elseif ($name -match '(?i)\.(json|xml|properties|cfg|conf|txt|yaml|yml|toml|ini|env|vdf|class|mf)$') {
        $reader = [IO.StreamReader]::new($stream)
        try {
            if ($reader.ReadToEnd() -match $secret) { [void] $issues.Add($name) }
        } finally { $reader.Dispose() }
    }
}

foreach ($file in [IO.Directory]::EnumerateFiles($root, '*', [IO.SearchOption]::AllDirectories)) {
    $counts.files++
    $stream = [IO.File]::OpenRead($file)
    try { Inspect-Item $file.Substring($root.Length + 1) $stream }
    finally { $stream.Dispose() }
}
"Files: $($counts.files), archives: $($counts.archives), entries: $($counts.entries), Skiko DLLs: $($counts.skiko)"
if (-not $counts.archives -or -not $counts.skiko) { throw 'Missing runtime archives or Skiko native library' }
if ($issues.Count) {
    $issues | Sort-Object
    throw "Review $($issues.Count) flagged paths"
}
'No flagged paths or credential markers.'

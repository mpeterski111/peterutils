param([string]$OutputDirectory = 'docs/review')

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression
$projectRoot = Split-Path -Parent $PSScriptRoot
$snapshot = (& git -C $projectRoot rev-parse HEAD).Trim()
$destination = Join-Path $projectRoot $OutputDirectory
New-Item -ItemType Directory -Force -Path $destination | Out-Null
$entries = @(& git -C $projectRoot ls-tree -r $snapshot)
$inventory = [Collections.Generic.List[object]]::new()
$utf8 = [Text.UTF8Encoding]::new($false, $true)

# Read committed blobs instead of locked caches or files changed by a concurrent build.
$start = [Diagnostics.ProcessStartInfo]::new('git', 'cat-file --batch')
$start.WorkingDirectory = $projectRoot
$start.UseShellExecute = $false
$start.CreateNoWindow = $true
$start.RedirectStandardInput = $true
$start.RedirectStandardOutput = $true
$process = [Diagnostics.Process]::Start($start)
$output = $process.StandardOutput.BaseStream
try {
    foreach ($entry in $entries) {
        if ($entry -notmatch '^\d+ blob ([0-9a-f]+)\t(.+)$') { throw "Unexpected tree entry: $entry" }
        $blob = $matches[1]
        $path = $matches[2]
        $process.StandardInput.WriteLine($blob)
        $process.StandardInput.Flush()
        $header = [Text.StringBuilder]::new()
        while (($next = $output.ReadByte()) -ne 10) {
            if ($next -lt 0) { throw 'Unexpected end of git blob stream' }
            [void]$header.Append([char]$next)
        }
        if ($header.ToString() -notmatch '^[0-9a-f]+ blob (\d+)$') { throw "Invalid git blob header: $header" }
        $bytes = [byte[]]::new([int]$matches[1])
        $output.ReadExactly($bytes, 0, $bytes.Length)
        if ($output.ReadByte() -ne 10) { throw 'Invalid git blob delimiter' }
        $category = if ($path -match '^(\.gradle|build)/') { 'generated build output' }
            elseif ($path -match '^backups/') { 'local backup' }
            elseif ($path -match '^extras/') { 'unrelated extra' }
            elseif ($path -match '^releases/') { 'release artifact' }
            elseif ($path -match '^src/') { 'mod source or resource' }
            else { 'project support' }
        $checks = [Collections.Generic.List[string]]::new()
        $issues = [Collections.Generic.List[string]]::new()
        $lines = $null
        $extension = [IO.Path]::GetExtension($path).ToLowerInvariant()
        if ($category -in @('generated build output', 'local backup')) {
            $checks.Add('blob read; excluded from source analysis')
        } else {
            try {
                if ($extension -in @('.java','.json','.gradle','.properties','.ps1','.xml','.txt','.md','.js','.css','.html','.bat','.gitignore','.editorconfig','.gitattributes') -or $path -in @('gradlew','powershell','.gitignore','.editorconfig')) {
                    $text = $utf8.GetString($bytes)
                    $lines = ($text -split "`n").Count
                    $checks.Add('utf-8 text read')
                    if ($extension -eq '.json') {
                        $null = ConvertFrom-Json -InputObject $text -Depth 100
                        $checks.Add('json parsed')
                    }
                    if ($extension -eq '.ps1') {
                        $tokens = $null; $errors = $null
                        $null = [Management.Automation.Language.Parser]::ParseInput($text, [ref]$tokens, [ref]$errors)
                        if ($errors.Count) { throw 'PowerShell parse errors' }
                        $checks.Add('powershell parsed without executing')
                    }
                    if ($extension -eq '.java') {
                        $checks.Add('included in source/compiler review')
                        if ($text -match 'ProcessBuilder|Runtime\.getRuntime\(\)\.exec|System\.exit|java\.net\.|HttpClient') {
                            $issues.Add('process or network API requires review')
                        }
                    }
                } elseif ($extension -eq '.png') {
                    if ($bytes.Length -lt 24 -or [BitConverter]::ToString($bytes,0,8) -ne '89-50-4E-47-0D-0A-1A-0A') { throw 'Invalid PNG signature' }
                    $checks.Add('png signature and header present; mod images also decoded by resource checks')
                } elseif ($extension -in @('.jar','.zip')) {
                    $memory = [IO.MemoryStream]::new($bytes, $false)
                    $archive = [IO.Compression.ZipArchive]::new($memory, [IO.Compression.ZipArchiveMode]::Read)
                    try {
                        $checks.Add("zip directory read: $($archive.Entries.Count) entries; no code executed")
                        if ($archive.Entries | Where-Object FullName -Match '(^/|(^|/)\.\.(/|$))') { $issues.Add('unsafe archive entry path') }
                    } finally { $archive.Dispose(); $memory.Dispose() }
                } else {
                    $checks.Add('binary or support blob read')
                }
            } catch { $issues.Add($_.Exception.Message) }
        }
        $inventory.Add([ordered]@{path=$path;blob=$blob;bytes=$bytes.Length;category=$category;lines=$lines;checks=@($checks);issues=@($issues)})
    }
} finally {
    $process.StandardInput.Close()
    $process.WaitForExit()
    $process.Dispose()
}

$commits = foreach ($commit in @(& git -C $projectRoot rev-list --reverse $snapshot)) {
    $message = ((& git -C $projectRoot show -s '--format=%B' $commit) -join "`n").Trim()
    $changed = @(& git -C $projectRoot diff-tree --root --no-commit-id --name-only -r $commit)
    [ordered]@{commit=$commit;message=$message;lowercase=($message -ceq $message.ToLowerInvariant());changedFiles=$changed}
}
$report = [ordered]@{
    snapshot=$snapshot
    scope='every tracked blob and main-branch commit at this snapshot; automated structural checks plus targeted manual code review'
    limitations=@('minecraft was not launched','live Hypixel behavior and conflicts with installed third-party mods are unverified','structural inspection does not prove the absence of bugs')
    files=@($inventory)
    commits=@($commits)
}
$reportPath = Join-Path $destination 'repository-review.json'
[IO.File]::WriteAllText($reportPath, ($report | ConvertTo-Json -Depth 100), [Text.UTF8Encoding]::new($false))
Write-Output "Read $($inventory.Count) tracked files and $(@($commits).Count) commits."
$inventory | Where-Object {$_.issues.Count -gt 0} | ForEach-Object { Write-Output "$($_.path): $($_.issues -join '; ')" }
if (@($commits | Where-Object {-not $_.lowercase}).Count) { throw 'Commit messages are not all lowercase' }
Write-Output 'All commit messages are lowercase.'

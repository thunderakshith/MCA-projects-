param(
    [string]$Query,
    [string]$SqlFile,
    [string]$Server = "localhost\SQLEXPRESS",
    [string]$Database = "OnlineExamDB",
    [int]$MaxWidth = 40
)

if (-not $Query -and -not $SqlFile) {
    Write-Host 'Usage: t -Query "SELECT * FROM Students"'
    Write-Host '       t -SqlFile phase4_transactions.sql'
    exit
}

function Show-Result($reader) {
    $n = $reader.FieldCount
    $names = @(); $isNum = @()
    for ($i = 0; $i -lt $n; $i++) {
        $names += [string]$reader.GetName($i)
        $isNum += ($reader.GetFieldType($i).Name -in 'Int32','Int64','Int16','Byte','Decimal','Double','Single')
    }

    $rows = New-Object System.Collections.ArrayList
    while ($reader.Read()) {
        $r = New-Object string[] $n
        for ($i = 0; $i -lt $n; $i++) {
            if ($reader.IsDBNull($i)) {
                $v = 'NULL'
            } else {
                $o = $reader.GetValue($i)
                if ($o -is [datetime]) { $v = $o.ToString('yyyy-MM-dd HH:mm:ss') }
                else { $v = [string]$o }
            }
            $v = ($v -replace '\s+', ' ').Trim()
            if ($v.Length -gt $MaxWidth) { $v = $v.Substring(0, $MaxWidth - 3) + '...' }
            $r[$i] = $v
        }
        [void]$rows.Add($r)
    }

    $w = New-Object int[] $n
    for ($i = 0; $i -lt $n; $i++) { $w[$i] = $names[$i].Length }
    foreach ($r in $rows) {
        for ($i = 0; $i -lt $n; $i++) {
            if ($r[$i].Length -gt $w[$i]) { $w[$i] = $r[$i].Length }
        }
    }

    $sep = '+'
    for ($i = 0; $i -lt $n; $i++) { $sep += ('-' * ($w[$i] + 2)) + '+' }

    Write-Host $sep
    $h = '|'
    for ($i = 0; $i -lt $n; $i++) { $h += ' ' + $names[$i].PadRight($w[$i]) + ' |' }
    Write-Host $h
    Write-Host $sep
    foreach ($r in $rows) {
        $l = '|'
        for ($i = 0; $i -lt $n; $i++) {
            if ($isNum[$i]) { $l += ' ' + $r[$i].PadLeft($w[$i]) + ' |' }
            else            { $l += ' ' + $r[$i].PadRight($w[$i]) + ' |' }
        }
        Write-Host $l
    }
    Write-Host $sep
    Write-Host ("(" + $rows.Count + " rows)")
}

$connStr = "Server=$Server;Database=$Database;Integrated Security=True;TrustServerCertificate=True;"
$conn = New-Object System.Data.SqlClient.SqlConnection $connStr
$conn.add_InfoMessage({ param($s, $e) Write-Host $e.Message })

try { $conn.Open() }
catch { Write-Host ("Could not connect: " + $_.Exception.Message) -ForegroundColor Red; exit }

if ($SqlFile) { $text = Get-Content -Raw -Encoding UTF8 -Path $SqlFile } else { $text = $Query }
$batches = [regex]::Split($text, '(?im)^\s*GO\s*$') | Where-Object { $_.Trim() }

foreach ($b in $batches) {
    $reader = $null
    try {
        $cmd = $conn.CreateCommand()
        $cmd.CommandText = $b
        $cmd.CommandTimeout = 120
        $reader = $cmd.ExecuteReader()
        do {
            if ($reader.FieldCount -gt 0) { Show-Result $reader; Write-Host '' }
        } while ($reader.NextResult())
        $reader.Close()
    } catch {
        Write-Host ("Msg: " + $_.Exception.Message) -ForegroundColor Red
        if ($reader -and -not $reader.IsClosed) { $reader.Close() }
    }
}
$conn.Close()
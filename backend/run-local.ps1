$ErrorActionPreference = 'Stop'

$repoRoot = Split-Path -Parent $PSScriptRoot
$dbConfigPath = Join-Path $repoRoot 'db\.my.cnf'

if (-not $env:DB_PASSWORD -and (Test-Path -LiteralPath $dbConfigPath)) {
  $localDbConfig = @{}
  foreach ($line in Get-Content -LiteralPath $dbConfigPath) {
    $match = [regex]::Match($line, '^\s*(?<key>user|password)\s*=\s*(?<value>.*?)\s*$')
    if ($match.Success) {
      $key = $match.Groups['key'].Value.ToLowerInvariant()
      $value = $match.Groups['value'].Value.Trim()
      if ($value.Length -ge 2 -and $value.StartsWith('"') -and $value.EndsWith('"')) {
        $value = $value.Substring(1, $value.Length - 2)
      }
      $localDbConfig[$key] = $value
    }
  }

  if (-not $env:DB_USERNAME -and $localDbConfig.ContainsKey('user')) {
    $env:DB_USERNAME = $localDbConfig['user']
  }
  if ($localDbConfig.ContainsKey('password')) {
    $env:DB_PASSWORD = $localDbConfig['password']
  }
}

if (-not $env:DB_PASSWORD) {
  throw 'Set DB_PASSWORD or add local MySQL credentials to the ignored db/.my.cnf file.'
}

$listener = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
if ($listener) {
  Write-Output "Backend is already listening on port 8080 (PID $($listener[0].OwningProcess))."
  exit 0
}

$jarPath = Join-Path $PSScriptRoot 'target\runclub-1.0.0.jar'
if (-not (Test-Path -LiteralPath $jarPath)) {
  throw 'Build backend/target/runclub-1.0.0.jar before starting the local backend.'
}

$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$stdoutPath = Join-Path $env:TEMP "runclub-backend-$stamp.stdout.log"
$stderrPath = Join-Path $env:TEMP "runclub-backend-$stamp.stderr.log"
$javaPath = (Get-Command java.exe -ErrorAction Stop).Source
$process = Start-Process `
  -FilePath $javaPath `
  -ArgumentList @('-jar', "`"$jarPath`"") `
  -WorkingDirectory $PSScriptRoot `
  -WindowStyle Hidden `
  -RedirectStandardOutput $stdoutPath `
  -RedirectStandardError $stderrPath `
  -PassThru

Write-Output "Backend started (PID $($process.Id)). Logs: $stdoutPath and $stderrPath"

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
Set-Location $root

Write-Host "=== Vibeathon environment check ===" -ForegroundColor Cyan

function Test-CommandExists($name) {
  $null -ne (Get-Command $name -ErrorAction SilentlyContinue)
}

$tools = @("node", "npm", "npx", "git")
foreach ($t in $tools) {
  if (Test-CommandExists $t) {
    $v = & $t --version 2>$null | Select-Object -First 1
    Write-Host "[OK] $t $v"
  } else {
    Write-Host "[FAIL] $t not found" -ForegroundColor Red
    exit 1
  }
}

if (-not (Test-Path ".cursor/mcp.json")) {
  Write-Host "[FAIL] .cursor/mcp.json missing" -ForegroundColor Red
  exit 1
}
Write-Host "[OK] .cursor/mcp.json present"

# Context7 reachability (GET may return 405 — server is up)
try {
  $r = Invoke-WebRequest -Uri "https://mcp.context7.com/mcp" -Method Get -TimeoutSec 15 -UseBasicParsing
  Write-Host "[OK] context7 endpoint HTTP $($r.StatusCode)"
} catch {
  $code = $_.Exception.Response.StatusCode.value__
  if ($code -eq 405) {
    Write-Host "[OK] context7 endpoint reachable (405 expected for GET)"
  } else {
    Write-Host "[WARN] context7 check: $($_.Exception.Message)" -ForegroundColor Yellow
  }
}

Write-Host "Checking Playwright MCP package..."
npx -y @playwright/mcp@latest --version | Out-Null
if ($LASTEXITCODE -eq 0) { Write-Host "[OK] @playwright/mcp runs" } else { Write-Host "[FAIL] @playwright/mcp" -ForegroundColor Red; exit 1 }

Write-Host "Checking Supabase MCP package..."
$sbJob = Start-Job { npx -y @supabase/mcp-server-supabase@latest 2>&1 }
Wait-Job $sbJob -Timeout 12 | Out-Null
$sbOut = Receive-Job $sbJob
Stop-Job $sbJob -ErrorAction SilentlyContinue
Remove-Job $sbJob -Force -ErrorAction SilentlyContinue
if ($sbOut -match "SUPABASE_ACCESS_TOKEN|access.token|Unauthorized") {
  Write-Host "[OK] @supabase/mcp-server-supabase starts (needs token in .env for full connect)"
} elseif ($sbOut) {
  Write-Host "[OK] @supabase/mcp-server-supabase package invoked"
} else {
  Write-Host "[WARN] Supabase MCP probe inconclusive — set SUPABASE_ACCESS_TOKEN in .env" -ForegroundColor Yellow
}

if (Test-Path ".env") {
  $envContent = Get-Content ".env" -Raw
  if ($envContent -match "SUPABASE_ACCESS_TOKEN\s*=\s*\S+") {
    Write-Host "[OK] .env has SUPABASE_ACCESS_TOKEN set"
  } else {
    Write-Host "[ACTION] Add SUPABASE_ACCESS_TOKEN to .env for Supabase MCP" -ForegroundColor Yellow
  }
} else {
  Write-Host "[ACTION] Copy .env.example to .env and add SUPABASE_ACCESS_TOKEN" -ForegroundColor Yellow
}

if (Test-Path "node_modules/@playwright/test") {
  Write-Host "[OK] @playwright/test installed"
} else {
  Write-Host "[HINT] Run: npm install && npm run playwright:install" -ForegroundColor Yellow
}

Write-Host "`nReload MCP in Cursor: Settings -> Tools & MCP -> refresh, or restart Cursor." -ForegroundColor Cyan
Write-Host "=== Done ===" -ForegroundColor Green
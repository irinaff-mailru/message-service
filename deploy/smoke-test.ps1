<#
.SYNOPSIS
  Smoke-тест messaging-platform, развёрнутой в Kubernetes на miniamd001.
  Прогоняет happy-path: signup x2 -> online-доставка по WebSocket -> offline -> homepage.
  Печатает PASS/FAIL по шагам и выходит с кодом 0 (всё зелёное) или 1 (есть провал).

.DESCRIPTION
  По умолчанию сам поднимает `kubectl port-forward svc/api-gateway 8080:80` к удалённому
  кластеру (через kubeconfig) и гасит его в конце. Если туннель уже открыт вручную —
  запусти с -SkipPortForward.

  Файл должен быть в UTF-8 с BOM (иначе Windows PowerShell 5.1 ломает кириллицу).

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File deploy/smoke-test.ps1
  powershell -ExecutionPolicy Bypass -File deploy/smoke-test.ps1 -SkipPortForward
#>
[CmdletBinding()]
param(
  [string]$Kubeconfig = "$env:USERPROFILE\.kube\configs\config_miniamd001",
  [string]$Namespace  = "messaging",
  [int]   $LocalPort  = 8080,
  [switch]$SkipPortForward
)

$ErrorActionPreference = 'Stop'
$BaseUrl  = "http://localhost:$LocalPort"
$WsBase   = "ws://localhost:$LocalPort"
$results  = [ordered]@{}
$pfProc   = $null
$aborted  = $false

function Write-Step($name, $ok, $detail) {
  $tag   = if ($ok) { 'PASS' } else { 'FAIL' }
  $color = if ($ok) { 'Green' } else { 'Red' }
  $suffix = if ($detail) { " - $detail" } else { '' }
  Write-Host ("[{0}] {1}{2}" -f $tag, $name, $suffix) -ForegroundColor $color
  $script:results[$name] = $ok
}

# --- WebSocket helpers (System.Net.WebSockets) ---
# ВАЖНО: [void] глушит VoidTaskResult, который GetResult() на не-генерик Task
# иначе выбрасывает в пайплайн и портит возврат функции.
function Connect-Ws([string]$url) {
  $ws  = New-Object System.Net.WebSockets.ClientWebSocket
  $cts = New-Object System.Threading.CancellationTokenSource
  $cts.CancelAfter(5000)
  [void]$ws.ConnectAsync([Uri]$url, $cts.Token).GetAwaiter().GetResult()
  return $ws
}

function Send-Ws($ws, [string]$json) {
  $bytes = [System.Text.Encoding]::UTF8.GetBytes($json)
  $seg   = New-Object System.ArraySegment[byte] -ArgumentList @(,$bytes)
  $cts   = New-Object System.Threading.CancellationTokenSource
  $cts.CancelAfter(5000)
  [void]$ws.SendAsync($seg, [System.Net.WebSockets.WebSocketMessageType]::Text, $true, $cts.Token).GetAwaiter().GetResult()
}

# Ждём один текстовый фрейм до timeoutMs; вернёт payload или $null.
function Receive-WsText($ws, [int]$timeoutMs) {
  $buffer = New-Object byte[] 8192
  $seg    = New-Object System.ArraySegment[byte] -ArgumentList @(,$buffer)
  $cts    = New-Object System.Threading.CancellationTokenSource
  $cts.CancelAfter($timeoutMs)
  $sb = New-Object System.Text.StringBuilder
  try {
    do {
      $res = $ws.ReceiveAsync($seg, $cts.Token).GetAwaiter().GetResult()
      if ($res.MessageType -eq [System.Net.WebSockets.WebSocketMessageType]::Close) { return $null }
      [void]$sb.Append([System.Text.Encoding]::UTF8.GetString($buffer, 0, $res.Count))
    } until ($res.EndOfMessage)
    return $sb.ToString()
  } catch {
    return $null   # таймаут / отмена
  }
}

function Close-Ws($ws) {
  if ($ws -and $ws.State -eq [System.Net.WebSockets.WebSocketState]::Open) {
    try {
      $cts = New-Object System.Threading.CancellationTokenSource
      $cts.CancelAfter(3000)
      [void]$ws.CloseAsync([System.Net.WebSockets.WebSocketCloseStatus]::NormalClosure, 'bye', $cts.Token).GetAwaiter().GetResult()
    } catch { }
  }
}

$bobWs = $null
$aliceWs = $null
try {
  # --- 0. port-forward ---
  if (-not $SkipPortForward) {
    if (-not (Test-Path $Kubeconfig)) { throw "kubeconfig не найден: $Kubeconfig" }
    Write-Host ">>> поднимаю port-forward svc/api-gateway ${LocalPort}:80 ..." -ForegroundColor Cyan
    $pfProc = Start-Process -FilePath 'kubectl' `
      -ArgumentList @('--kubeconfig', $Kubeconfig, '-n', $Namespace, 'port-forward', 'svc/api-gateway', "${LocalPort}:80") `
      -PassThru -WindowStyle Hidden
  }

  # ждём готовности gateway
  $ready = $false
  for ($i = 0; $i -lt 30; $i++) {
    try {
      $h = Invoke-RestMethod -Uri "$BaseUrl/actuator/health" -TimeoutSec 3
      if ($h.status -eq 'UP') { $ready = $true; break }
    } catch { Start-Sleep -Milliseconds 700 }
  }
  Write-Step 'gateway-reachable' $ready "$BaseUrl"
  if (-not $ready) { throw "gateway недоступен на $BaseUrl (port-forward не поднялся?)" }

  # --- 1. signup двух пользователей (уникальные имена -> идемпотентно) ---
  $sfx   = Get-Date -Format 'HHmmssfff'
  $hdr   = @{ 'Content-Type' = 'application/json' }
  $alice = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/users/signup" -Headers $hdr `
            -Body (@{ username = "alice_$sfx"; password = 'password123'; firstName = 'Alice' } | ConvertTo-Json)
  $bob   = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/users/signup" -Headers $hdr `
            -Body (@{ username = "bob_$sfx";   password = 'password123'; firstName = 'Bob'   } | ConvertTo-Json)
  $okSignup = [bool]$alice.token -and [bool]$bob.token -and [bool]$bob.userId
  Write-Step 'signup' $okSignup "alice=$($alice.userId) bob=$($bob.userId)"

  # --- 2. online-доставка по WebSocket ---
  $bobWs   = Connect-Ws "$WsBase/ws?token=$($bob.token)"
  $aliceWs = Connect-Ws "$WsBase/ws?token=$($alice.token)"
  Start-Sleep -Milliseconds 1500   # дать инстансам зарегистрировать online в connection-manager

  $textOnline = "online-$([guid]::NewGuid().ToString('N').Substring(0,8))"
  Send-Ws $aliceWs (@{ recipientId = $bob.userId; text = $textOnline } | ConvertTo-Json -Compress)

  $received = Receive-WsText $bobWs 15000
  $okOnline = $received -and ($received -match [Regex]::Escape($textOnline))
  Write-Step 'ws-online-delivery' $okOnline $(if ($received) { "получено: $received" } else { 'фрейм не пришёл за 15с' })

  # --- 3. offline -> homepage ---
  # Получатель Carl НИКОГДА не открывает WS -> гарантированно offline (без гонки
  # close->offline). Сообщение Alice сохраняется как пропущенное и забирается через homepage.
  Close-Ws $bobWs; $bobWs = $null
  $carl = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/users/signup" -Headers $hdr `
            -Body (@{ username = "carl_$sfx"; password = 'password123'; firstName = 'Carl' } | ConvertTo-Json)

  $textOffline = "offline-$([guid]::NewGuid().ToString('N').Substring(0,8))"
  Send-Ws $aliceWs (@{ recipientId = $carl.userId; text = $textOffline } | ConvertTo-Json -Compress)

  # ВНИМАНИЕ: переменную нельзя называть $home — $HOME в PowerShell read-only.
  $okOffline = $false; $deadline = (Get-Date).AddSeconds(15)
  while ((Get-Date) -lt $deadline) {
    try {
      # cache-buster: gateway кэширует GET-ответы (local-response-cache, TTL 30s),
      # иначе первый пустой ответ залипнет на весь цикл опроса.
      $missed = Invoke-RestMethod -Uri "$BaseUrl/api/chat/homepage?userId=$($carl.userId)&_=$([guid]::NewGuid())" `
                  -Headers @{ Authorization = "Bearer $($carl.token)" } -TimeoutSec 5
      if ($missed | Where-Object { $_.text -eq $textOffline }) { $okOffline = $true; break }
    } catch { }
    Start-Sleep -Milliseconds 500
  }
  Write-Step 'offline-homepage' $okOffline $(if ($okOffline) { "пропущенное забрано: $textOffline" } else { 'сообщение не найдено в homepage' })

} catch {
  $aborted = $true
  Write-Host "ОШИБКА: $($_.Exception.Message)" -ForegroundColor Red
} finally {
  Close-Ws $bobWs
  Close-Ws $aliceWs
  if ($pfProc -and -not $pfProc.HasExited) {
    Write-Host ">>> гашу port-forward (pid $($pfProc.Id))" -ForegroundColor Cyan
    Stop-Process -Id $pfProc.Id -Force -ErrorAction SilentlyContinue
  }
}

# --- итог ---
Write-Host ""
Write-Host "================ ИТОГ ================"
$failed = 0
foreach ($k in $results.Keys) {
  $ok = $results[$k]
  if (-not $ok) { $failed++ }
  Write-Host (" {0,-22} {1}" -f $k, $(if ($ok) { 'PASS' } else { 'FAIL' })) -ForegroundColor $(if ($ok) { 'Green' } else { 'Red' })
}
Write-Host "====================================="
if ($failed -eq 0 -and -not $aborted -and $results.Count -ge 4) {
  Write-Host "ВСЁ ЗЕЛЁНОЕ" -ForegroundColor Green
  exit 0
} else {
  if ($aborted) { Write-Host "ПРЕРВАНО из-за ошибки (см. выше)" -ForegroundColor Red }
  Write-Host "ПРОВАЛЕНО/не выполнено шагов: $([math]::Max($failed, 4 - $results.Count))" -ForegroundColor Red
  exit 1
}

$ErrorActionPreference = 'Stop'

Set-StrictMode -Version Latest

$listener = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Loopback, 0)
$listener.Start()
$port = ([System.Net.IPEndPoint]$listener.LocalEndpoint).Port
$listener.Stop()

$env:PORT = "$port"
$url = "http://localhost:$port/"

Write-Host ""
Write-Host "Starting Smart Inventory Management on $url"
Write-Host "If your terminal supports clickable links, click the URL below:"
Write-Host $url
Write-Host ""

Push-Location $PSScriptRoot
try {
    & .\mvnw.cmd spring-boot:run
    exit $LASTEXITCODE
} finally {
    Pop-Location
}

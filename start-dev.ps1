$root = Split-Path -Parent $MyInvocation.MyCommand.Path

Write-Host "Starting Sree Selvan Industries local stack..." -ForegroundColor Cyan
Write-Host "  Backend  -> http://localhost:8080"
Write-Host "  Customer -> http://localhost:5173"
Write-Host "  Admin    -> http://localhost:5174"

Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$root\backend'; mvn spring-boot:run -Dspring-boot.run.profiles=dev -Dspring-boot.run.arguments=--server.port=8080"
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$root\frontend\customer'; npm run dev"
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$root\frontend\admin'; npm run dev"

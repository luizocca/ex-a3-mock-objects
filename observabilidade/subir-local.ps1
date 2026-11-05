# Sobe Prometheus + Grafana SEM Docker (versão portátil, sem precisar de administrador).
# Pré-requisito: a aplicação rodando em http://localhost:8080
# Uso:  powershell -ExecutionPolicy Bypass -File .\observabilidade\subir-local.ps1
# Parar: feche as duas janelas que abrirem (ou Stop-Process -Name prometheus,grafana*)

$ErrorActionPreference = "Stop"
$obs  = $PSScriptRoot
$port = Join-Path $obs "portatil"
$down = Join-Path $port "downloads"
New-Item -ItemType Directory -Force $down | Out-Null

$promDir = Join-Path $port "prometheus-2.54.1.windows-amd64"
$grafDir = Join-Path $port "grafana-v11.2.0"

if (-not (Test-Path $promDir)) {
    Write-Host "Baixando Prometheus..."
    Invoke-WebRequest "https://github.com/prometheus/prometheus/releases/download/v2.54.1/prometheus-2.54.1.windows-amd64.zip" -OutFile "$down\prometheus.zip"
    Expand-Archive "$down\prometheus.zip" -DestinationPath $port
}
if (-not (Test-Path $grafDir)) {
    Write-Host "Baixando Grafana..."
    Invoke-WebRequest "https://dl.grafana.com/oss/release/grafana-11.2.0.windows-amd64.zip" -OutFile "$down\grafana.zip"
    Expand-Archive "$down\grafana.zip" -DestinationPath $port
}

# --- Prometheus (http://localhost:9090) ---
Start-Process -FilePath "$promDir\prometheus.exe" -WorkingDirectory "$obs\prometheus" -ArgumentList @(
    "--config.file=prometheus-local.yml",
    "--storage.tsdb.path=$port\prometheus-data"
)

# --- Grafana (http://localhost:3000) ---
New-Item -ItemType Directory -Force "$port\grafana-data" | Out-Null  # o Grafana não cria essa pasta sozinho
$env:PROMETHEUS_URL             = "http://localhost:9090"
$env:DASHBOARDS_DIR             = "$obs\grafana\dashboards"
$env:GF_PATHS_PROVISIONING      = "$obs\grafana\provisioning"
$env:GF_PATHS_DATA              = "$port\grafana-data"
$env:GF_SECURITY_ADMIN_USER     = "admin"
$env:GF_SECURITY_ADMIN_PASSWORD = "admin"
# acesso de leitura sem login (só para uso local / prints)
$env:GF_AUTH_ANONYMOUS_ENABLED  = "true"
$env:GF_AUTH_ANONYMOUS_ORG_ROLE = "Viewer"
Start-Process -FilePath "$grafDir\bin\grafana.exe" -WorkingDirectory $grafDir -ArgumentList @("server", "--homepath", $grafDir)

Write-Host ""
Write-Host "Prometheus: http://localhost:9090/targets"
Write-Host "Grafana:    http://localhost:3000/d/gestao-jogos  (admin / admin)"

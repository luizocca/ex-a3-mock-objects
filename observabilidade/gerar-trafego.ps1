# Gera tráfego na API para popular os gráficos do Grafana.
# Uso (com a aplicação rodando):  powershell -ExecutionPolicy Bypass -File .\observabilidade\gerar-trafego.ps1
param([string]$Base = "http://localhost:8080", [int]$Rodadas = 20)

$json = "application/json"
for ($i = 1; $i -le $Rodadas; $i++) {
    # jogo antigo (será finalizado) e jogo recente (não será)
    $dataAntiga = (Get-Date).AddDays(-10).ToString("yyyy-MM-dd")
    $antigo  = Invoke-RestMethod -Method Post -Uri "$Base/jogos" -ContentType $json -Body "{`"descricao`":`"Jogo antigo $i`",`"data`":`"$dataAntiga`"}"
    $recente = Invoke-RestMethod -Method Post -Uri "$Base/jogos" -ContentType $json -Body "{`"descricao`":`"Jogo recente $i`"}"

    foreach ($p in @(@{n="Ana";m=(Get-Random -Max 500)}, @{n="Bruno";m=(Get-Random -Max 500)}, @{n="Carla";m=(Get-Random -Max 500)})) {
        Invoke-RestMethod -Method Post -Uri "$Base/jogos/$($antigo.id)/resultados" -ContentType $json -Body "{`"participante`":`"$($p.n)`",`"metrica`":$($p.m)}" | Out-Null
    }
    Invoke-RestMethod -Method Post -Uri "$Base/jogos/$($antigo.id)/julgar" | Out-Null
    Invoke-RestMethod -Method Get  -Uri "$Base/jogos" | Out-Null

    # gera alguns erros de propósito (404 e 422) para aparecerem no painel de status
    try { Invoke-RestMethod -Method Get -Uri "$Base/jogos/999999" } catch { }
    try { Invoke-RestMethod -Method Post -Uri "$Base/jogos/$($recente.id)/julgar" } catch { }

    if ($i % 5 -eq 0) {
        $r = Invoke-RestMethod -Method Post -Uri "$Base/jogos/finalizar"
        Write-Host "Rodada $i - finalizados: $($r.totalFinalizados)"
    }
    Start-Sleep -Milliseconds 500
}
Write-Host "Pronto. Veja o Grafana em http://localhost:3000"

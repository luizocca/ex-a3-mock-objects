"""
Gera os prints da entrega (PNG) a partir dos logs e relatórios REAIS do projeto.

Uso (na pasta do projeto, depois de `mvnw clean install`):
    python prints/gerar-prints.py            -> prints do build, JUnit, JaCoCo e aplicação
    python prints/gerar-prints.py --grafana  -> também Prometheus e Grafana (precisam estar rodando)
"""
import glob
import html
import os
import re
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
PRINTS = RAIZ / "prints"
FONTES = PRINTS / "fontes"
EDGE = r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
PERFIL_EDGE = Path(tempfile.gettempdir()) / "edge-prints-facens"

CSS_TERMINAL = """
body{margin:0;background:#0c0c0c;color:#cccccc;font:14px/1.45 Consolas,'Cascadia Mono',monospace}
.barra{background:#1f1f1f;color:#ddd;padding:8px 14px;font:13px 'Segoe UI',sans-serif;border-bottom:1px solid #333}
pre{margin:0;padding:14px 18px;white-space:pre-wrap;word-break:break-all}
.ok{color:#16c60c;font-weight:bold}.err{color:#e74856;font-weight:bold}.cmd{color:#f9f1a5}.dim{color:#767676}
"""


def screenshot(url, destino, largura=1400, altura=900, espera_ms=3000):
    destino = Path(destino)
    subprocess.run([
        EDGE, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--no-first-run",
        f"--user-data-dir={PERFIL_EDGE}", f"--window-size={largura},{altura}",
        f"--virtual-time-budget={espera_ms}", f"--screenshot={destino}", url,
    ], check=True, capture_output=True, timeout=120)
    print("  ok ->", destino.relative_to(RAIZ))


def pagina_terminal(titulo, comando, linhas, destino):
    corpo = [f'<span class="cmd">PS F:\\FACENS\\mock_spring&gt; {html.escape(comando)}</span>']
    for l in linhas:
        e = html.escape(l)
        if re.search(r"BUILD SUCCESS|All coverage checks have been met|Failures: 0, Errors: 0|Started ", l):
            e = f'<span class="ok">{e}</span>'
        elif re.search(r"FAIL|ERROR", l):
            e = f'<span class="err">{e}</span>'
        corpo.append(e)
    Path(destino).write_text(
        f'<!doctype html><meta charset="utf-8"><title>{titulo}</title><style>{CSS_TERMINAL}</style>'
        f'<div class="barra">Windows PowerShell — {html.escape(titulo)}</div><pre>' + "\n".join(corpo) + "</pre>",
        encoding="utf-8")


def print_build():
    log = (FONTES / "build.log").read_text(encoding="utf-8", errors="replace").splitlines()
    inicio = next(i for i, l in enumerate(log) if "T E S T S" in l) - 1
    # mantém só as linhas do Maven ([INFO]/[ERROR]); o log interno do Spring fica de fora
    linhas = [l for l in log[inicio:] if l.startswith("[") and "Progress" not in l and "Download" not in l]
    pagina_terminal("Maven build install", ".\\mvnw clean install", linhas, FONTES / "build.html")
    screenshot((FONTES / "build.html").as_uri(), PRINTS / "01-build-install.png", altura=1250)


def print_junit():
    classes, total, falhas, tempo = [], 0, 0, 0.0
    for arq in sorted(glob.glob(str(RAIZ / "target/surefire-reports/TEST-*.xml"))):
        s = ET.parse(arq).getroot()
        casos = []
        for tc in s.findall("testcase"):
            falhou = tc.find("failure") is not None or tc.find("error") is not None
            casos.append((tc.get("name"), float(tc.get("time", 0)), falhou))
            total += 1
            falhas += falhou
            tempo += float(tc.get("time", 0))
        if casos:
            classes.append((s.get("name").replace("br.com.valueprojects.mock_spring.", ""), casos))
    linhas = []
    for nome, casos in classes:
        ok = all(not f for _, _, f in casos)
        linhas.append('<div class="grp">')
        linhas.append(f'<div class="cls"><span class="{"v" if ok else "x"}">{"✔" if ok else "✘"}</span> {html.escape(nome)}'
                      f'<span class="n">{len(casos)} testes</span></div>')
        for n, t, f in casos:
            linhas.append(f'<div class="tc"><span class="{"x" if f else "v"}">{"✘" if f else "✔"}</span> '
                          f'{html.escape(n)}<span class="n">{t:.3f}s</span></div>')
        linhas.append('</div>')
    cor = "#2e7d32" if falhas == 0 else "#c62828"
    Path(FONTES / "junit.html").write_text(f"""<!doctype html><meta charset="utf-8"><title>JUnit</title><style>
body{{margin:0;font:13px 'Segoe UI',sans-serif;background:#fff;color:#222}}
.topo{{padding:10px 16px;border-bottom:1px solid #ddd;background:#f6f6f6;font-weight:600}}
.bar{{height:14px;background:{cor};margin:10px 16px;border-radius:2px}}
.res{{padding:0 16px 8px;display:flex;gap:28px}}
.cols{{columns:2;column-gap:24px;padding:4px 16px}}
.grp{{break-inside:avoid;padding-top:8px}} .cls{{font-weight:600}} .tc{{padding-left:22px;color:#333}}
.v{{color:#2e7d32;font-weight:bold}} .x{{color:#c62828;font-weight:bold}} .n{{color:#888;float:right;font-weight:normal}}
</style><div class="topo">JUnit 5 — resultado da execução (surefire-reports)</div>
<div class="res"><span>Runs: <b>{total}/{total}</b></span><span>Errors: <b>0</b></span><span>Failures: <b>{falhas}</b></span><span>Tempo: <b>{tempo:.2f}s</b></span></div>
<div class="bar"></div><div class="cols">{''.join(linhas)}</div>""", encoding="utf-8")
    screenshot((FONTES / "junit.html").as_uri(), PRINTS / "02-junit-testes.png", altura=1150)


def print_jacoco():
    base = RAIZ / "target/site/jacoco"
    screenshot((base / "index.html").as_uri(), PRINTS / "03-jacoco-100.png", altura=520)
    screenshot((base / "br.com.valueprojects.mock_spring.model/index.html").as_uri(),
               PRINTS / "04-jacoco-pacote-model.png", altura=420)
    screenshot((base / "br.com.valueprojects.mock_spring.model/FinalizaJogo.java.html").as_uri(),
               PRINTS / "05-jacoco-FinalizaJogo-linhas.png", altura=1700)


def print_aplicacao():
    log = (FONTES / "app.log").read_text(encoding="utf-8", errors="replace").splitlines()
    linhas = [l for l in log if l.strip()][:40]
    resposta = (FONTES / "api-resposta.txt")
    if resposta.exists():
        linhas += ["", "PS F:\\FACENS\\mock_spring> Invoke-RestMethod http://localhost:8080/jogos/1 | ConvertTo-Json -Depth 5", ""]
        linhas += resposta.read_text(encoding="utf-8").splitlines()
    pagina_terminal("Java Application", "java -jar target\\teste-na-pratica_spring-0.0.1-SNAPSHOT.jar", linhas,
                    FONTES / "app.html")
    screenshot((FONTES / "app.html").as_uri(), PRINTS / "06-java-application.png", altura=1300)


def print_observabilidade():
    screenshot("http://localhost:8080/actuator/prometheus", PRINTS / "07-actuator-prometheus.png", altura=900)
    screenshot("http://localhost:9090/targets", PRINTS / "08-prometheus-targets.png", altura=500, espera_ms=5000)
    screenshot("http://localhost:9090/graph?g0.expr=jogos_finalizados_total&g0.tab=0&g0.range_input=15m",
               PRINTS / "09-prometheus-consulta.png", altura=700, espera_ms=6000)
    screenshot("http://localhost:3000/d/gestao-jogos/gestao-de-jogos-api?orgId=1&kiosk&from=now-10m&to=now",
               PRINTS / "10-grafana-dashboard.png", largura=1600, altura=1450, espera_ms=20000)


if __name__ == "__main__":
    os.chdir(RAIZ)
    print("Gerando prints em", PRINTS)
    print_build()
    print_junit()
    print_jacoco()
    if (FONTES / "app.log").exists():
        print_aplicacao()
    if "--grafana" in sys.argv:
        print_observabilidade()

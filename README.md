# Gestão de Jogos – Ex_A3 Mock Objects

Projeto da disciplina **DevOps e QA (FACENS)**. Trio: Giulia, Luiz e Henrique.

Spring Boot 3.3 · Java 17 · Maven · JUnit 5 · Mockito · JaCoCo (100% de cobertura) · Prometheus · Grafana

## Executar

```powershell
.\mvnw clean install          # testes + cobertura (falha se < 100%) + jar
.\mvnw spring-boot:run        # API em http://localhost:8080/jogos
```

Observabilidade sem Docker: `observabilidade\subir-local.ps1` · com Docker: `cd observabilidade; docker compose up -d`

## Documentação

- [ENTREGA.md](ENTREGA.md) – respostas e explicações das Práticas 1 a 4
- [PAREAMENTO.md](PAREAMENTO.md) – roteiro da programação em trio
- [prints/](prints/) – evidências (build, JUnit, JaCoCo, Prometheus, Grafana)

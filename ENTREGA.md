# Ex_A3 – Mock Objects · Gestão de Jogos

Como executar (pasta do projeto):

| O quê | Comando |
|---|---|
| Testes + cobertura + jar (build install) | `.\mvnw clean install` |
| Relatório JaCoCo | abrir `target/site/jacoco/index.html` |
| Rodar a aplicação | `.\mvnw spring-boot:run` **ou** Run As → Java Application em `Mock_SpringApplication` |
| Rodar os testes no IDE | Run As → JUnit Test na pasta `src/test/java` |

> No Eclipse/STS, depois de abrir: botão direito no projeto → **Maven → Update Project** (o `pom.xml` ganhou dependências novas).

---

## Prática 1- Responda as questões de entendimentos sobre Mocks abaixo:
1. Faça rodar a aplicação e “print” o resultado, os testes devem passar com Java application, JUNIT e build install (verificar a pasta target e o pom do projeto).





2. Quais classes de negócios foram projetadas para atender o estudo de caso?
As classes de negócio projetadas foram Jogo, que armazena os dados da partida e controla sua finalização; Participante, que representa os jogadores; Resultado, que relaciona o participante à pontuação obtida; Juiz, que identifica a maior e a menor pontuação; FinalizaJogo, que verifica quais jogos devem ser finalizados e solicita sua atualização; e Pagamento, que representa o valor e a data do pagamento. 

3. Quais são os problemas encontrados em testar com dependências reais – DAO REAL
Ao testar com um DAO real, os testes dependem da conexão com o banco de dados, das configurações e dos registros existentes. Isso pode deixar a execução mais lenta e causar falhas que não estão relacionadas à regra de negócio. No projeto, o JogoDao tenta se conectar ao MySQL, então o banco precisa estar disponível e configurado. Também existe o risco de alterar dados durante os testes. 
Ele lê colunas que não existem na consulta (rs2.getInt("id") e rs2.getDouble("metrica"), enquanto o SELECT devolve PARTICIPANTE_ID e VALOR) e monta SQL por concatenação. Um teste de unidade com mock não pega esses erros. 

4. Entender a complexidade de se projetar DAO Falso. Explique.
Criar um DAO falso exige implementar uma versão simplificada do acesso ao banco, geralmente usando listas em memória. É necessário reproduzir operações como salvar, consultar e atualizar. A dificuldade é manter esse comportamento parecido com o DAO real. No projeto, o JogoDaoFalso utiliza uma lista para armazenar os jogos, mas o método atualiza() não realiza nenhuma ação. Por isso, ele pode não representar corretamente uma atualização no banco. 

5. Entender a importância da Injeção de Dependência em Testes. Explique.
A injeção de dependência permite fornecer os objetos que uma classe utiliza, em vez de criá-los dentro dela. Assim, consigo substituir uma dependência real por um mock durante o teste. No projeto, a classe FinalizaJogo recebe o DAO pelo construtor. Isso permite testar a finalização dos jogos sem precisar acessar o banco de dados, deixando os testes mais rápidos e controlados. 

6. Entender as formas de Injeção de Dependência.
As principais formas são:
 Pelo construtor: a dependência é recebida na criação do objeto, como em new FinalizaJogo(dao).
 Por setter: a dependência é informada depois da criação do objeto, por um método como setDao(dao).
 Por campo: a dependência é inserida diretamente no atributo, por exemplo, usando @Autowired no Spring.
No projeto, é utilizada a injeção pelo construtor. Isso deixa claro que a classe FinalizaJogo depende de um DAO, pois é necessário fornecer esse objeto ao criar uma instância, como em new FinalizaJogo(dao). 

7. Entender a importância de se trabalhar com Mocks: (1) Stub (estado) e Mock (comportamento), explicando conforme código.
Stubs e mocks permitem testar uma classe sem utilizar suas dependências reais. O stub fornece uma resposta preparada para montar o cenário. No código, isso acontece nesta configuração:
when(daoFalso.emAndamento()).thenReturn(jogosAnteriores);
Com isso, a consulta retorna os jogos definidos no teste, sem acessar o banco. Depois, verifico o estado dos jogos e o total finalizado:
assertTrue(jogo1.isFinalizado());
assertEquals(2, finalizador.getTotalFinalizados());
Já o mock permite verificar o comportamento, ou seja, como a classe interagiu com sua dependência:
verify(daoFalso, times(1)).atualiza(jogo1);
Nesse caso, verifico se a atualização foi solicitada uma vez. O mesmo objeto do Mockito pode fornecer respostas como stub e ter suas chamadas verificadas como mock.


8. Qual a finalidade do método “Verify” do Mockito?
O método verify() serve para conferir se um método de um mock foi chamado, com quais argumentos e quantas vezes. No projeto, ele verifica se o método atualiza() foi chamado para o jogo esperado:
verify(daoFalso, times(1)).atualiza(jogo1);
Assim, é possível confirmar que a classe solicitou a atualização do jogo. Essa verificação comprova a chamada ao DAO, mas não uma gravação real no banco, pois o DAO utilizado é um mock.


---

## Prática 2 – Salvar antes de enviar o SMS

### O que mudou no código
- `infra/EnviadorDeSms` (nova interface): o serviço externo de SMS.
- `infra/PersistenciaDeJogos` (nova interface): implementada por `JogoDao`, `JogoDaoFalso` e `PersistenciaJpa`.
- `Juiz.getVencedor()`: devolve o participante com a maior pontuação.
- `Jogo.vencedor`: o vencedor é salvo junto com o jogo.
- `FinalizaJogo`, para cada jogo da semana anterior: **finaliza → identifica o vencedor → `dao.atualiza()` → só então `sms.envia()`**. Se `atualiza()` lança exceção, o SMS daquele jogo não é enviado e o jogo entra no contador `getTotalDeFalhas()`.

### Testes – `src/test/java/.../pratica2/FinalizaJogoComSmsTest.java`

| Teste | Técnica | O que garante |
|---|---|---|
| `deveSalvarAntesDeEnviarSms` | `InOrder` | `atualiza(jogo)` acontece antes de `envia(...)` |
| `deveRespeitarOrdemParaCadaJogo` | `InOrder` | salvar1 → SMS1 → salvar2 → SMS2 |
| `deveSalvarJogoFinalizadoComVencedor` | `doAnswer` + `verifyNoInteractions` | na hora de salvar o jogo já está finalizado, com vencedor, e nenhum SMS saiu ainda |
| `naoDeveEnviarSmsSeFalharAoSalvar` | `doThrow` + `verifyNoInteractions(sms)` | sem salvar, não há SMS |
| `falhaEmUmJogoNaoAfetaOsOutros` | `doThrow` + `never()` | o jogo que falhou não gera SMS; os outros seguem normalmente |
| `naoDeveFinalizarJogosRecentes` | `never()` | jogo desta semana não é salvo nem notificado |
| `semJogosNaoDeveFazerNada` | `verifyNoMoreInteractions` | só consulta a base |
| `jogoSemResultadosNaoGeraSms` | `verify` + `verifyNoInteractions` | é salvo, mas sem vencedor não há SMS |
| `mensagemDoSmsInformaVitoria` | `ArgumentCaptor` | conteúdo da mensagem |

**Stub x Mock nesses testes:** `when(dao.emAndamento()).thenReturn(...)` é **stub** (prepara o estado). `verify`, `inOrder` e `verifyNoInteractions` são **mock** (verificam o comportamento).

### Cobertura JaCoCo = 100%
O `pom.xml` tem uma regra `jacoco:check` que faz o build falhar se a cobertura de linhas ou de branches for menor que 100%. Resultado atual: 228/228 linhas e 56/56 branches, com 54 testes.
Ficam fora da contagem, com justificativa no pom: `infra/JogoDao`, que precisa de um MySQL real (é exatamente o que os mocks substituem), e `Mock_SpringApplication.main`, que só sobe a aplicação.

---

## Prática 3 – Testes de integração e de API

Arquitetura criada: `JogoController` → `JogoService` → `JogoRepository` (Spring Data JPA) → H2 em memória. O `FinalizaJogo` é reaproveitado sem nenhuma alteração por meio do adaptador `PersistenciaJpa`.

Endpoints: `POST /jogos`, `GET /jogos`, `GET /jogos/{id}`, `POST /jogos/{id}/resultados`, `POST /jogos/{id}/julgar`, `POST /jogos/finalizar`.

### MockMvc – `controller/JogoControllerTest.java`
**Como funciona:** `@WebMvcTest(JogoController.class)` sobe **somente a camada web** (controller, `@RestControllerAdvice`, conversão JSON e validação). O `MockMvc` executa a requisição pelo `DispatcherServlet` **sem abrir porta nem subir um Tomcat**. O `JogoService` é trocado por `@MockBean`, então o teste controla as respostas com `when(...)` e confere a resposta HTTP com `status()` e `jsonPath()`.

**Vantagens:** é rápido (sem banco), isola o controller e testa de verdade o contrato HTTP: status 201/400/404/422, formato do JSON, validação `@NotBlank` e tratamento de erros. Por exemplo, `postComDescricaoVaziaDeveRetornar400ESemChamarService` usa `verifyNoInteractions(service)` para provar que a validação barrou a requisição antes de chegar ao service.

### @DataJpaTest – `repository/JogoRepositoryTest.java`
**Como funciona:** sobe **somente a camada JPA**: entidades, repositories, Hibernate e um H2 em memória. Cada teste roda dentro de uma transação que sofre **rollback** ao final, então a base começa limpa em todo teste. O `TestEntityManager.flush()` + `clear()` força o SQL real e apaga o cache, de modo que a leitura seguinte vem mesmo do banco.

**Vantagens:** valida o mapeamento (`@OneToMany`, cascata, `@OrderColumn`, datas) e as queries derivadas (`findByFinalizadoFalse`, `countByFinalizadoFalse`) com SQL de verdade, sem precisar de um MySQL instalado, e muito mais rápido que um `@SpringBootTest`.

### Testes de Repository
**O que testam:** a camada que conversa com o banco: se o objeto é salvo e lido corretamente, se as consultas filtram o que deveriam e se os relacionamentos são persistidos em cascata. No projeto, o mesmo teste também exercita o adaptador `PersistenciaJpa` (`adaptadorJpaDeveAtualizarJogoFinalizadoComVencedor`).

**Vantagens:** pegam erros que mocks **não** pegam, como os problemas de nome de coluna que existem no `JogoDao` original. Eles complementam os testes de unidade: o mock garante a **regra**, e o teste de repository garante a **persistência**.

### Teste de API com mocks – `integracao/JogoApiIntegrationTest.java`
**Como funciona:** `@SpringBootTest` + `@AutoConfigureMockMvc` sobe a aplicação **inteira** (controller, service, JPA, H2 e actuator). Só o que é **externo** ao sistema, o gateway de SMS, vira `@MockBean`. O teste `fluxoCompletoFinalizaSalvaVencedorEEnviaSms` percorre o fluxo pela API: cria um jogo antigo e um recente, anota resultados, julga, chama `POST /jogos/finalizar`, confere pelo `GET` que o jogo foi gravado como finalizado com o vencedor e, por fim, verifica com `verify(sms).envia(...)` que o SMS saiu só para o vencedor certo.

**Vantagens:** garante que as camadas funcionam juntas (configuração do Spring, JSON e banco) sem depender de serviços de terceiros e sem efeitos colaterais, já que nenhum SMS real é enviado.

> Também há o `service/JogoServiceTest.java`, um teste **unitário** puro com `@ExtendWith(MockitoExtension.class)` e `@Mock`, que não carrega nada do Spring.

**Pirâmide resultante:** muitos testes de unidade rápidos (model, service, Prática 2), alguns de fatia (`@WebMvcTest` e `@DataJpaTest`) e poucos de integração completa.

---

## Prática 4 – Observabilidade (Prometheus + Grafana)

### O que foi feito
- **Spring Boot Actuator + Micrometer** expõem as métricas em `http://localhost:8080/actuator/prometheus`.
- **Métricas de negócio** (personalizadas):
  - `jogos_criados_total` (contador, `JogoService`)
  - `jogos_finalizados_total` (contador, `JogoService`)
  - `sms_enviados_total` (contador, `SmsSimulado`)
  - `jogos_em_andamento` (gauge que consulta o banco)
- **Métricas técnicas** (automáticas): requisições HTTP com histograma de latência (`http_server_requests_seconds`), JVM (heap e GC), CPU, pool de conexões HikariCP.
- Pasta `observabilidade/`:
  - `docker-compose.yml`: Prometheus (porta 9090) + Grafana (porta 3000)
  - `prometheus/prometheus.yml`: coleta a aplicação a cada 5s
  - `prometheus/alertas.yml`: alertas de aplicação fora do ar, erros 5xx acima de 5% e p95 acima de 500ms
  - `grafana/`: datasource e dashboard **"Gestão de Jogos - API"** já provisionados (16 painéis)
  - `gerar-trafego.ps1`: gera requisições para popular os gráficos

### Como subir – sem Docker (versão portátil, usada nos prints)
1. Rodar a aplicação (`.\mvnw spring-boot:run`).
2. `powershell -ExecutionPolicy Bypass -File .\observabilidade\subir-local.ps1`. Na primeira vez ele baixa o Prometheus e o Grafana para `observabilidade/portatil/`.
3. `powershell -ExecutionPolicy Bypass -File .\observabilidade\gerar-trafego.ps1`
4. Prometheus: http://localhost:9090/targets · Grafana: http://localhost:3000/d/gestao-jogos (usuário admin, senha admin)
5. Para parar: `Stop-Process -Name prometheus,grafana`

### Como subir – com Docker
1. Instalar o **Docker Desktop**.
2. Rodar a aplicação (`.\mvnw spring-boot:run`).
3. `cd observabilidade` e depois `docker compose up -d`.
4. `powershell -ExecutionPolicy Bypass -File .\gerar-trafego.ps1`
5. Abrir o Grafana em http://localhost:3000 (usuário admin, senha admin) → Dashboards → Gestão de Jogos.
   No Prometheus (http://localhost:9090 → Status → Targets) o alvo `gestao-jogos` deve aparecer como **UP**.

### Justificativa
- **Testes não bastam em produção.** Os testes provam que a regra funciona com os cenários que imaginamos. A observabilidade mostra o que acontece com o tráfego e os dados reais.
- **Monitorar a regra de negócio, não só a infraestrutura.** O painel "Finalizados x SMS enviados" permite enxergar em produção a mesma regra que a Prática 2 testou: `sms_enviados_total` **nunca** pode ser maior que `jogos_finalizados_total`. Se for, há um bug ou uma inconsistência.
- **Detectar problemas antes do usuário.** Os alertas avisam quando a aplicação cai, quando a taxa de erro sobe ou quando a latência degrada.
- **Diagnóstico mais rápido** (menor MTTR): com latência por endpoint, status HTTP, heap, CPU e conexões do pool, dá para saber se o problema está no código, no banco ou na JVM.
- **DevOps / feedback contínuo.** Depois de cada deploy dá para comparar as métricas e decidir com dados se a versão está saudável ou se é preciso fazer rollback.
- **Prometheus** coleta as métricas (modelo *pull*) e as guarda como série temporal. **Grafana** transforma essas séries em painéis e alertas visuais.

---

## Prints gerados (`prints/`)

| Arquivo | Prática / item |
|---|---|
| `01-build-install.png` | P1: build install (54 testes, `All coverage checks have been met`, `BUILD SUCCESS`) |
| `02-junit-testes.png` | P1/P2: resultado JUnit de todos os testes |
| `03-jacoco-100.png` | P2: JaCoCo com 100% de instruções e branches |
| `04-jacoco-pacote-model.png` | P2: cobertura das classes de negócio |
| `05-jacoco-FinalizaJogo-linhas.png` | P2: linhas do `FinalizaJogo` todas verdes |
| `06-java-application.png` | P1: aplicação rodando como Java Application + SMS simulados no log |
| `07-actuator-prometheus.png` | P4: endpoint de métricas |
| `08-prometheus-targets.png` | P4: Prometheus coletando a aplicação (UP) |
| `09-prometheus-consulta.png` | P4: consulta `jogos_finalizados_total` |
| `10-grafana-dashboard.png` | P4: dashboard no Grafana |

Para gerar de novo: `.\mvnw clean install` e depois `python prints/gerar-prints.py` (acrescente `--grafana` com a aplicação, o Prometheus e o Grafana rodando).
O print do **JUnit dentro do IDE** precisa ser tirado à mão: no VS Code, abrir a aba *Testing* (ícone de frasco) → *Run All Tests* → print da árvore verde.

# Ex_A3 – Mock Objects · Gestão de Jogos

**DevOps e QA – FACENS** · Trio: Giulia, Luiz e Henrique

> Documentos complementares: [ENTREGA.md](ENTREGA.md) (resumo técnico) · [PAREAMENTO.md](PAREAMENTO.md) (roteiro do trio) · [prints/](prints/) (evidências)

## Identificação

As quatro práticas foram concluídas: o build passa com 54 testes, 0 falhas e 100% de cobertura de linhas e de branches no JaCoCo.

| Item | Conteúdo |
| --- | --- |
| Disciplina | DevOps e QA – FACENS |
| Atividade | Ex_A3 – Aprendendo sobre Mock Objects |
| Trio | Giulia, Luiz e Henrique |
| Projeto | Gestão de Jogos (Spring Boot 3.3.3, Java 17, Maven, JUnit 5, Mockito, JaCoCo 0.8.12) |
| Estudo de caso | Finalizar os jogos da semana anterior, salvar o vencedor e avisá-lo por SMS |

**Como executar**

| O quê | Comando |
| --- | --- |
| Testes, cobertura e jar | `.\mvnw clean install` |
| Relatório de cobertura | `target/site/jacoco/index.html` |
| Aplicação | `.\mvnw spring-boot:run` ou Run As → Java Application em `Mock_SpringApplication` |
| Prometheus e Grafana | `observabilidade/subir-local.ps1` (sem Docker) ou `docker compose up -d` |

## Prática 1 – Entendendo Mocks

A aplicação roda como Java Application, os testes passam no JUnit e o `mvnw clean install` gera o jar em `target/` com `BUILD SUCCESS`. Os prints estão no fim desta seção.

### Quais classes de negócio foram projetadas para atender o estudo de caso?

As classes de negócio projetadas foram `Jogo`, que armazena os dados da partida e controla sua finalização; `Participante`, que representa os jogadores; `Resultado`, que relaciona o participante à pontuação obtida; `Juiz`, que identifica a maior e a menor pontuação; `FinalizaJogo`, que verifica quais jogos devem ser finalizados e solicita sua atualização; e `Pagamento`, que representa o valor e a data do pagamento.

O `CriadorDeJogo` não é de negócio: é um *Test Data Builder* para montar cenários de teste. O `Pagamento` ainda não é usado por nenhuma regra.

### Quais são os problemas encontrados em testar com dependências reais (DAO real)?

Ao testar com um DAO real, os testes dependem da conexão com o banco de dados, das configurações e dos registros existentes. Isso deixa a execução mais lenta e causa falhas que não têm relação com a regra de negócio. No projeto, o `JogoDao` tenta se conectar ao MySQL, então o banco precisa estar disponível e configurado. Também existe o risco de alterar dados durante os testes.

O próprio `JogoDao` mostra outro risco: ele lê colunas que a consulta não devolve (`rs2.getInt("id")` e `rs2.getDouble("metrica")`, enquanto o SELECT traz `PARTICIPANTE_ID` e `VALOR`). Um teste com mock não pega esse erro. Por isso o mock testa a regra, e o acesso ao banco precisa do seu próprio teste de integração (Prática 3).

### Entender a complexidade de se projetar um DAO falso

Criar um DAO falso exige implementar uma versão simplificada do acesso ao banco, geralmente usando listas em memória. É necessário reproduzir operações como salvar, consultar e atualizar, e manter esse comportamento parecido com o do DAO real. No projeto, o `JogoDaoFalso` usa uma lista para armazenar os jogos, mas o método `atualiza()` não faz nada, então não representa uma atualização de verdade.

No projeto original havia ainda um problema maior: o `JogoDaoFalso` não tinha nenhum tipo em comum com o `JogoDao`, e o `FinalizaJogo` recebia um `JogoDao`. Ou seja, o DAO falso nem podia ser injetado. Para resolver, criamos a interface `PersistenciaDeJogos`, implementada pelos dois. A lista do DAO falso também é `static`, o que faz o estado vazar de um teste para outro.

### Entender a importância da Injeção de Dependência em testes

A injeção de dependência permite fornecer os objetos que uma classe usa, em vez de criá-los dentro dela. Assim, é possível trocar uma dependência real por um mock durante o teste. No projeto, o `FinalizaJogo` recebe o DAO pelo construtor, o que permite testar a finalização dos jogos sem acessar o banco de dados e deixa os testes mais rápidos e controlados.

### Entender as formas de Injeção de Dependência

| Forma | Como funciona | Exemplo |
| --- | --- | --- |
| Construtor | a dependência é recebida na criação do objeto | `new FinalizaJogo(dao, sms)` |
| Setter | a dependência é informada depois da criação, por um método | `setDao(dao)` |
| Campo | a dependência é inserida direto no atributo pelo framework | `@Autowired private JogoDao dao;` |

O projeto usa a injeção pelo construtor. Ela deixa explícito que o `FinalizaJogo` depende de um DAO, porque não dá para criar o objeto sem fornecê-lo. O `JogoService` e o `JogoController` da Prática 3 também recebem suas dependências pelo construtor.

### Entender a importância de se trabalhar com Mocks: Stub (estado) e Mock (comportamento)

Stubs e mocks permitem testar uma classe sem usar suas dependências reais. O **stub** fornece uma resposta preparada para montar o cenário. No código, isso acontece nesta configuração:

```java
when(daoFalso.emAndamento()).thenReturn(jogosAnteriores);
```

Com isso, a consulta devolve os jogos definidos no teste, sem acessar o banco. Depois, verificamos o **estado** dos jogos e o total finalizado:

```java
assertTrue(jogo1.isFinalizado());
assertEquals(2, finalizador.getTotalFinalizados());
```

Já o **mock** permite verificar o **comportamento**, ou seja, como a classe interagiu com sua dependência:

```java
verify(daoFalso, times(1)).atualiza(jogo1);
```

Nesse caso, verificamos se a atualização foi solicitada uma vez. O mesmo objeto do Mockito pode fornecer respostas como stub e ter suas chamadas verificadas como mock.

### Qual a finalidade do método verify do Mockito?

O `verify()` confere se um método de um mock foi chamado, com quais argumentos e quantas vezes. No projeto, ele verifica se `atualiza()` foi chamado para o jogo esperado: `verify(daoFalso, times(1)).atualiza(jogo1);`. Isso confirma que a classe pediu a atualização do jogo. A verificação comprova a chamada ao DAO, mas não uma gravação real no banco, porque o DAO usado é um mock.

Variantes usadas na Prática 2: `never()` (nunca foi chamado), `verifyNoInteractions()` (o mock não foi tocado) e `inOrder()` (a ordem das chamadas).

### Execução: build install, JUnit e Java Application

Uma correção no projeto base: em `JulgamentoTest`, a classe interna não tinha `@Nested`, então o JUnit 5 ignorava o teste `naoDeveJulgarSemResultado`. Adicionamos a anotação, e ele passou a rodar.

**Build install:** 54 testes, 0 falhas, `All coverage checks have been met` e `BUILD SUCCESS`.

![Saída do mvnw clean install com BUILD SUCCESS](prints/01-build-install.png)

**JUnit:** os 54 testes passando, agrupados por classe.

![Resultado JUnit com 54 de 54 testes verdes](prints/02-junit-testes.png)

**JUnit no IDE (VS Code):** 54 de 54 testes verdes.

![JUnit no VS Code com 54 de 54 testes](prints/11-junit-ide.png)

**Java Application:** a aplicação subindo e os SMS simulados registrados no log após a finalização.

![Aplicação Spring Boot rodando com os SMS simulados no log](prints/06-java-application.png)

## Prática 2 – Estudo de caso ampliado

O `FinalizaJogo` agora salva o jogo finalizado com o vencedor e só depois envia o SMS; se o salvamento falhar, o SMS daquele jogo nunca é enviado. Nove testes com mocks garantem essa regra, e o JaCoCo exige 100% de cobertura para o build passar.

### Regra de negócio implementada

Para cada jogo em andamento que começou há 7 dias ou mais, o `FinalizaJogo`:

1. finaliza o jogo;
2. identifica o vencedor com o `Juiz` (a maior pontuação);
3. salva o jogo e o vencedor pela interface `PersistenciaDeJogos`;
4. somente se o passo 3 deu certo, envia o SMS ao vencedor pela interface `EnviadorDeSms`.

Se o salvamento lança exceção, o jogo entra em `getTotalDeFalhas()`, nenhum SMS sai para ele e o processamento segue para o próximo jogo. Jogo sem resultados é finalizado e salvo, mas sem vencedor não há SMS.

![Fluxo do FinalizaJogo por jogo: 3 decisões, 1 caminho com SMS](prints/00-fluxo-pratica2.png)

Só um caminho termina em SMS, e ele passa obrigatoriamente pelo salvamento. Os caminhos sem SMS são os que os testes com `doThrow`, `never()` e `verifyNoInteractions` cobrem.

```java
private void finalizaSalvaENotifica(Jogo jogo) {
    jogo.finaliza();
    Participante vencedor = identificaVencedor(jogo);
    jogo.setVencedor(vencedor);

    try {
        dao.atualiza(jogo);          // 1º: salva na base
    } catch (RuntimeException e) {
        falhas++;                    // não salvou -> não pode enviar SMS
        return;
    }

    total++;
    if (vencedor != null) {
        sms.envia(vencedor, mensagemDeVitoria(vencedor, jogo));   // 2º: só então o SMS
    }
}
```

O `JogoDao` e o `EnviadorDeSms` chegam pelo construtor (`new FinalizaJogo(dao, sms)`), por isso os testes trocam os dois por mocks.

### Casos de teste (`FinalizaJogoComSmsTest`)

| Teste | Técnica do Mockito | O que garante |
| --- | --- | --- |
| `deveSalvarAntesDeEnviarSms` | `InOrder` | `atualiza(jogo)` acontece antes de `envia(...)` |
| `deveRespeitarOrdemParaCadaJogo` | `InOrder` | salvar 1 → SMS 1 → salvar 2 → SMS 2 |
| `deveSalvarJogoFinalizadoComVencedor` | `doAnswer` + `verifyNoInteractions` | na hora de salvar, o jogo já está finalizado, com vencedor, e nenhum SMS saiu |
| `naoDeveEnviarSmsSeFalharAoSalvar` | `doThrow` + `verifyNoInteractions(sms)` | sem salvar, não há SMS |
| `falhaEmUmJogoNaoAfetaOsOutros` | `doThrow` + `never()` | o jogo que falhou não gera SMS; os outros seguem |
| `naoDeveFinalizarJogosRecentes` | `never()` + `verifyNoInteractions` | jogo desta semana não é salvo nem notificado |
| `semJogosNaoDeveFazerNada` | `verifyNoMoreInteractions` | só consulta a base |
| `jogoSemResultadosNaoGeraSms` | `verify` + `verifyNoInteractions` | é salvo, mas sem vencedor não há SMS |
| `mensagemDoSmsInformaVitoria` | `ArgumentCaptor` | o texto do SMS contém o vencedor e o jogo |

Nesses testes, `when(dao.emAndamento()).thenReturn(...)` é o **stub** (prepara o estado), enquanto `verify`, `inOrder` e `verifyNoInteractions` usam o objeto como **mock** (verificam o comportamento).

```java
@Test
public void deveSalvarAntesDeEnviarSms() {
    Jogo jogo = jogoAntigo("Cata moedas", ana, bruno);
    when(dao.emAndamento()).thenReturn(List.of(jogo));      // STUB

    finalizador.finaliza();

    InOrder ordem = inOrder(dao, sms);
    ordem.verify(dao).emAndamento();                        // buscou os jogos
    ordem.verify(dao).atualiza(jogo);                       // 1º salvou
    ordem.verify(sms).envia(eq(ana), anyString());          // 2º enviou o SMS
    ordem.verifyNoMoreInteractions();
}

@Test
public void naoDeveEnviarSmsSeFalharAoSalvar() {
    Jogo jogo = jogoAntigo("Cata moedas", ana, bruno);
    when(dao.emAndamento()).thenReturn(List.of(jogo));
    doThrow(new RuntimeException("Banco fora do ar")).when(dao).atualiza(jogo);

    finalizador.finaliza();

    verifyNoInteractions(sms);                               // nenhum SMS
    assertEquals(0, finalizador.getTotalFinalizados());
    assertEquals(1, finalizador.getTotalDeFalhas());
}
```

**Prova de que os testes protegem a regra:** ao inverter `dao.atualiza(jogo)` e `sms.envia(...)` no `FinalizaJogo`, 5 dos 9 testes falham, entre eles os de `InOrder` e `doAnswer`, sem nenhuma outra mudança.

### Cobertura de 100% com JaCoCo

O `pom.xml` tem uma execução `jacoco:check` que faz o build falhar se a cobertura de linhas ou de branches ficar abaixo de 100%. Resultado: 228 de 228 linhas e 56 de 56 branches, em 18 classes.

Duas classes ficam fora da contagem, com a justificativa escrita no pom: o `JogoDao` real, que depende de um MySQL externo (é justamente o que os mocks substituem), e o `main` do Spring Boot, que só sobe a aplicação.

### Programação em trio

A prática foi feita em trio, com papéis que rodam a cada rodada: o **piloto** digita, o **navegador** decide o próximo teste e o **revisor** confere a regra, roda os testes e olha a cobertura. Em cada rodada, o trio reescreve três testes seguindo TDD e registra quem ocupou cada papel.

| Rodada | Piloto | Navegador | Revisor | Testes |
| --- | --- | --- | --- | --- |
| 1 | Giulia | Luiz | Henrique | ordem salvar → SMS (`InOrder`, `doAnswer`) |
| 2 | Henrique | Giulia | Luiz | falhas ao salvar e jogo sem resultados (`doThrow`, `never`, `verifyNoInteractions`) |
| 3 | Luiz | Henrique | Giulia | jogos recentes, lista vazia e mensagem (`verifyNoMoreInteractions`, `ArgumentCaptor`) |
| 4 | todos | todos | todos | `mvnw clean install` com 100% no JaCoCo |

**JaCoCo, visão geral:** 0 de 864 instruções e 0 de 56 branches sem cobertura.

![Relatório JaCoCo com 100% de cobertura](prints/03-jacoco-100.png)

**Pacote de negócio (`model`):** todas as classes com 100%.

![Cobertura das classes do pacote model](prints/04-jacoco-pacote-model.png)

**`FinalizaJogo` linha a linha:** todas as linhas verdes, incluindo o caminho de falha.

![Código do FinalizaJogo com todas as linhas cobertas](prints/05-jacoco-FinalizaJogo-linhas.png)

## Prática 3 – Testes de integração e de API

A regra virou uma API REST com Spring Data JPA e banco H2, testada em quatro níveis: unidade (service), fatia web (MockMvc), fatia JPA (`@DataJpaTest`) e integração completa com o SMS mockado.

O caminho de uma requisição é `JogoController` → `JogoService` → `JogoRepository` → H2. O `FinalizaJogo` foi reaproveitado sem nenhuma alteração, por meio do adaptador `PersistenciaJpa`, que implementa a mesma interface `PersistenciaDeJogos` usada nos mocks.

| Endpoint | O que faz |
| --- | --- |
| `POST /jogos` | cria um jogo (descrição obrigatória, data opcional) |
| `GET /jogos` e `GET /jogos/{id}` | lista ou busca (404 se não existe) |
| `POST /jogos/{id}/resultados` | anota o resultado de um participante |
| `POST /jogos/{id}/julgar` | devolve primeiro, último e vencedor (422 sem resultados) |
| `POST /jogos/finalizar` | aplica a regra da Prática 2 |

### MockMvc para testes de controller (`JogoControllerTest`, 10 testes)

**Como funciona:** `@WebMvcTest(JogoController.class)` sobe só a camada web (controller, `@RestControllerAdvice`, conversão JSON e validação). O `MockMvc` envia a requisição pelo `DispatcherServlet` sem abrir porta nem subir o Tomcat. O `JogoService` é trocado por `@MockBean`, então o teste define as respostas com `when(...)` e confere o HTTP com `status()` e `jsonPath()`.

**Vantagens:** é rápido, porque não usa banco; isola o controller; e testa de verdade o contrato HTTP (status 201, 400, 404 e 422, formato do JSON, validação `@NotBlank`).

```java
@WebMvcTest(JogoController.class)          // só a camada web
class JogoControllerTest {

    @Autowired private MockMvc mvc;          // simula o HTTP sem servidor
    @MockBean  private JogoService service;  // o service vira mock

    @Test
    void postComDescricaoVaziaDeveRetornar400ESemChamarService() throws Exception {
        mvc.perform(post("/jogos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"descricao\":\"\"}"))
           .andExpect(status().isBadRequest());   // a validação barrou

        verifyNoInteractions(service);            // e o service nem foi chamado
    }

    @Test
    void getPorIdInexistenteDeveRetornar404() throws Exception {
        when(service.buscar(99)).thenThrow(new JogoNaoEncontradoException(99)); // stub

        mvc.perform(get("/jogos/99"))
           .andExpect(status().isNotFound())
           .andExpect(jsonPath("$.detail").value("Jogo 99 não encontrado"));
    }
}
```

### Como funciona o `@DataJpaTest`, de forma aplicada (`JogoRepositoryTest`, 4 testes)

**Como funciona:** sobe só a camada JPA (entidades, repositories, Hibernate e um H2 em memória). Cada teste roda dentro de uma transação que sofre rollback no fim, então a base começa limpa em todos. Usamos `TestEntityManager.flush()` e `clear()` para forçar o SQL real e apagar o cache, de modo que a leitura seguinte vem do banco e não da memória.

**Vantagens:** valida o mapeamento (`@OneToMany` em cascata, `@OrderColumn`, datas) e as consultas derivadas (`findByFinalizadoFalse`, `countByFinalizadoFalse`) com SQL de verdade, sem precisar instalar um MySQL, e bem mais rápido que subir a aplicação inteira.

### Testes de repository e suas vantagens

O teste de repository verifica a camada que conversa com o banco: se o objeto é salvo e lido corretamente, se as consultas filtram o que deveriam e se os relacionamentos são gravados em cascata. No projeto, o mesmo teste exercita o adaptador `PersistenciaJpa`, provando que um jogo finalizado com vencedor realmente fica gravado.

A vantagem é pegar erros que o mock não pega, como os nomes de coluna errados do `JogoDao` original. Os dois tipos se completam: o mock garante a regra, e o teste de repository garante a persistência.

```java
@DataJpaTest                       // só JPA + H2; rollback ao fim de cada teste
@Import(PersistenciaJpa.class)     // o adaptador usado pelo FinalizaJogo
class JogoRepositoryTest {

    @Autowired private JogoRepository repository;
    @Autowired private PersistenciaJpa persistencia;
    @Autowired private TestEntityManager em;

    @Test
    void adaptadorJpaDeveAtualizarJogoFinalizadoComVencedor() {
        Participante ana = new Participante("Ana");
        Jogo jogo = repository.save(new CriadorDeJogo().para("Xadrez")
                .resultado(ana, 10.0).resultado(new Participante("Bia"), 5.0).constroi());
        em.flush(); em.clear();                         // grava e esquece o cache

        Jogo carregado = persistencia.emAndamento().get(0);   // mesma interface do FinalizaJogo
        carregado.finaliza();
        carregado.setVencedor(carregado.getResultados().get(0).getParticipante());
        persistencia.atualiza(carregado);
        em.flush(); em.clear();

        Jogo doBanco = repository.findById(jogo.getId()).orElseThrow();  // lê do H2
        assertTrue(doBanco.isFinalizado());
        assertEquals("Ana", doBanco.getVencedor().getNome());
    }
}
```

### Testes de API com mocks em Java e Spring Boot (`JogoApiIntegrationTest`, 4 testes)

**Como funciona:** `@SpringBootTest` com `@AutoConfigureMockMvc` sobe a aplicação inteira (controller, service, JPA, H2 e actuator). Só o que é externo ao sistema, o gateway de SMS, vira `@MockBean`. Assim o teste percorre a API de ponta a ponta sem enviar nenhum SMS de verdade, e no fim verifica a chamada ao mock.

**Vantagens:** prova que as camadas funcionam juntas (configuração do Spring, JSON e banco), sem depender de serviços de terceiros e sem efeitos colaterais.

```java
@SpringBootTest                    // a aplicação inteira
@AutoConfigureMockMvc              // chamadas HTTP simuladas
class JogoApiIntegrationTest {

    @Autowired private MockMvc mvc;
    @MockBean  private EnviadorDeSms sms;   // só o serviço externo é mock

    @Test
    void fluxoCompletoFinalizaSalvaVencedorEEnviaSms() throws Exception {
        int antigo = criaJogo("Cata moedas", LocalDate.now().minusDays(10)); // POST /jogos
        anota(antigo, "Ana", 150);
        anota(antigo, "Bruno", 300);                 // Bruno vence
        int recente = criaJogo("Quiz", LocalDate.now());

        mvc.perform(post("/jogos/finalizar"))
           .andExpect(jsonPath("$.totalFinalizados").value(1));  // só o antigo

        mvc.perform(get("/jogos/" + antigo))                       // gravou no H2
           .andExpect(jsonPath("$.finalizado").value(true))
           .andExpect(jsonPath("$.vencedor.nome").value("Bruno"));
        mvc.perform(get("/jogos/" + recente))
           .andExpect(jsonPath("$.finalizado").value(false));

        verify(sms).envia(argThat(p -> p.getNome().equals("Bruno")), anyString()); // SMS só ao vencedor
    }
}
```

O `JogoServiceTest` (10 testes) completa a pirâmide como teste de unidade puro: usa `@ExtendWith(MockitoExtension.class)` e `@Mock`, sem carregar nada do Spring.

## Prática 4 – Observabilidade com Prometheus e Grafana

A aplicação expõe métricas técnicas e de negócio; o Prometheus as coleta a cada 5 segundos e o Grafana as mostra num painel de 16 gráficos, com três alertas configurados.

### O que foi feito

- **Spring Boot Actuator + Micrometer** expõem as métricas em `/actuator/prometheus`.
- **Prometheus** coleta esse endpoint a cada 5 s e avalia as regras de alerta.
- **Grafana** lê o Prometheus e mostra o painel "Gestão de Jogos - API", que já sobe configurado.
- Duas formas de subir: `docker compose up -d` ou o script `subir-local.ps1`, que roda as versões portáteis sem Docker. Os prints foram feitos com a versão portátil.

### Métricas

| Métrica | Tipo | Origem | O que mostra |
| --- | --- | --- | --- |
| `jogos_criados_total` | contador | `JogoService` | jogos cadastrados pela API |
| `jogos_finalizados_total` | contador | `JogoService` | jogos finalizados e salvos com vencedor |
| `sms_enviados_total` | contador | `SmsSimulado` | SMS de vitória enviados |
| `jogos_em_andamento` | gauge | consulta ao banco | jogos ainda não finalizados |
| `http_server_requests_seconds` | histograma | automática | requisições por endpoint, status HTTP e latência p95 |
| `jvm_memory_used_bytes`, `process_cpu_usage`, `hikaricp_connections_*` | gauges | automáticas | memória, CPU e pool de conexões |

### Alertas

| Alerta | Condição |
| --- | --- |
| `AplicacaoFora` | o Prometheus não consegue coletar a aplicação por mais de 30 s |
| `TaxaDeErros5xxAlta` | mais de 5% das requisições com erro 5xx por 1 min |
| `LatenciaP95Alta` | p95 acima de 500 ms por 2 min |

### Justificativa

- **Testes não bastam em produção.** Eles provam que a regra funciona nos cenários que imaginamos; a observabilidade mostra o que acontece com tráfego e dados reais.
- **Monitorar a regra de negócio, não só a infraestrutura.** O gráfico "Finalizados x SMS enviados" mostra em produção a mesma regra testada na Prática 2: `sms_enviados_total` nunca pode passar de `jogos_finalizados_total`. Se passar, há um bug.
- **Detectar antes do usuário.** Os alertas avisam quando a aplicação cai, quando os erros sobem ou quando a latência piora.
- **Diagnosticar mais rápido.** Com latência por endpoint, status HTTP, memória, CPU e conexões, dá para saber se o problema está no código, no banco ou na JVM.
- **Feedback contínuo de DevOps.** Depois de cada deploy, as métricas mostram se a versão está saudável ou se é preciso voltar a anterior.

**Endpoint de métricas** da aplicação (`/actuator/prometheus`).

![Endpoint actuator/prometheus com as métricas](prints/07-actuator-prometheus.png)

**Prometheus coletando a aplicação:** alvo `gestao-jogos` com estado UP.

![Prometheus Targets com gestao-jogos UP](prints/08-prometheus-targets.png)

**Consulta no Prometheus:** `jogos_finalizados_total` ao longo do tempo.

![Consulta jogos_finalizados_total no Prometheus](prints/09-prometheus-consulta.png)

**Painel no Grafana:** 80 jogos finalizados e 80 SMS enviados, com as duas linhas coincidindo; 0% de erro 5xx.

![Dashboard Gestão de Jogos no Grafana](prints/10-grafana-dashboard.png)

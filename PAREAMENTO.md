# Prática 2 – Roteiro de programação em trio

**Trio:** Giulia · Luiz · Henrique
**Técnica:** programação em pares adaptada para três pessoas (*trio/mob programming*), com papéis que **rodam** a cada rodada.

## Papéis

| Papel | O que faz |
|---|---|
| **Piloto (driver)** | Único que digita. Só escreve o que o navegador pede e pensa em voz alta. |
| **Navegador** | Decide *o que* escrever: qual cenário testar, qual stub montar, qual `verify` usar. Não toca no teclado. |
| **Revisor / testador** | Lê a regra de negócio, procura o caso que está faltando, roda o `mvnw test` e confere a cobertura no JaCoCo. |

Rotação: ao fim de cada rodada, **piloto → revisor → navegador → piloto**.

## Rodadas (a partir de `FinalizaJogoComSmsTest`)

Para que o trio pratique de verdade, cada rodada segue **TDD**: o piloto apaga (ou comenta) os testes da rodada, o navegador dita, o trio escreve, roda o teste e compara com a versão pronta.

| Rodada | Piloto | Navegador | Revisor | Testes | Conceito praticado |
|---|---|---|---|---|---|
| 1 | Giulia | Luiz | Henrique | `deveSalvarAntesDeEnviarSms`, `deveRespeitarOrdemParaCadaJogo`, `deveSalvarJogoFinalizadoComVencedor` | Stub (`when/thenReturn`), `InOrder`, `doAnswer` |
| 2 | Henrique | Giulia | Luiz | `naoDeveEnviarSmsSeFalharAoSalvar`, `falhaEmUmJogoNaoAfetaOsOutros`, `jogoSemResultadosNaoGeraSms` | `doThrow`, `verifyNoInteractions`, `never()` |
| 3 | Luiz | Henrique | Giulia | `naoDeveFinalizarJogosRecentes`, `semJogosNaoDeveFazerNada`, `mensagemDoSmsInformaVitoria` | `verifyNoMoreInteractions`, `ArgumentCaptor` |
| 4 (todos) | — | — | — | `.\mvnw clean install` | Conferir 100% no JaCoCo e o `BUILD SUCCESS` |

> Os nomes acima são uma sugestão. Troquem à vontade, desde que cada um passe pelos três papéis.

## Perguntas para o navegador fazer em cada teste
1. Qual é o **cenário**? Que dados o stub `emAndamento()` precisa devolver?
2. Estou verificando **estado** (assert no objeto) ou **comportamento** (`verify` no mock)?
3. A regra diz **"só depois de salvar"**. Este teste provaria um bug se alguém invertesse as duas linhas no `FinalizaJogo`?

**Experimento sugerido:** inverter `dao.atualiza(jogo)` e `sms.envia(...)` no `FinalizaJogo`, rodar os testes e ver quais falham. Depois desfazer a inversão. Isso mostra que os testes protegem a regra.

## Registro da sessão (preencher)

| Rodada | Data/hora | Piloto | Navegador | Revisor | Resultado (passou? o que discutimos?) |
|---|---|---|---|---|---|
| 1 | | | | | |
| 2 | | | | | |
| 3 | | | | | |
| 4 | | | | | |

## Evidências para anexar
- Uma foto ou print da sessão por rodada, mostrando quem estava no teclado.
- O print `prints/02-junit-testes.png` (todos verdes) e o `prints/03-jacoco-100.png`.
- Opcional, se usarem git: um commit por rodada com os outros dois como coautores:
  ```
  git commit -m "Rodada 1: testes de ordem salvar -> SMS" -m "Co-authored-by: Nome <email@exemplo.com>"
  ```

package br.com.valueprojects.mock_spring.pratica2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.Calendar;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import br.com.valueprojects.mock_spring.builder.CriadorDeJogo;
import br.com.valueprojects.mock_spring.model.FinalizaJogo;
import br.com.valueprojects.mock_spring.model.Jogo;
import br.com.valueprojects.mock_spring.model.Participante;
import infra.EnviadorDeSms;
import infra.JogoDao;

/**
 * Prática 2 - Regra: depois de finalizar os jogos da semana anterior, salvar na base
 * (com o vencedor) e SÓ DEPOIS enviar SMS ao vencedor. Sem salvar, nunca há SMS.
 *
 * - JogoDao  -> mock. É stub quando programamos emAndamento() e mock quando verificamos atualiza().
 * - EnviadorDeSms -> mock. Só verificamos comportamento (se/quando/ordem das chamadas).
 */
public class FinalizaJogoComSmsTest {

	private JogoDao dao;
	private EnviadorDeSms sms;
	private FinalizaJogo finalizador;

	private Participante ana;
	private Participante bruno;
	private Participante carla;
	private Calendar semanaPassada;

	@BeforeEach
	public void setUp() {
		dao = mock(JogoDao.class);
		sms = mock(EnviadorDeSms.class);
		finalizador = new FinalizaJogo(dao, sms); // injeção de dependência pelo construtor

		ana = new Participante(1, "Ana");
		bruno = new Participante(2, "Bruno");
		carla = new Participante(3, "Carla");

		semanaPassada = Calendar.getInstance();
		semanaPassada.add(Calendar.DAY_OF_MONTH, -10);
	}

	private Jogo jogoAntigo(String descricao, Participante vencedor, Participante perdedor) {
		return new CriadorDeJogo().para(descricao).naData(semanaPassada)
				.resultado(perdedor, 100.0)
				.resultado(vencedor, 200.0)
				.constroi();
	}

	@Test
	@DisplayName("Deve salvar o jogo ANTES de enviar o SMS ao vencedor (InOrder)")
	public void deveSalvarAntesDeEnviarSms() {
		Jogo jogo = jogoAntigo("Cata moedas", ana, bruno);
		when(dao.emAndamento()).thenReturn(List.of(jogo)); // STUB

		finalizador.finaliza();

		InOrder ordem = inOrder(dao, sms);
		ordem.verify(dao).emAndamento();                 // 0º: buscou os jogos
		ordem.verify(dao).atualiza(jogo);                // 1º: salvou
		ordem.verify(sms).envia(eq(ana), anyString());   // 2º: só então enviou o SMS
		ordem.verifyNoMoreInteractions();
	}

	@Test
	@DisplayName("Com vários jogos: cada um é salvo antes do seu SMS")
	public void deveRespeitarOrdemParaCadaJogo() {
		Jogo jogo1 = jogoAntigo("Cata moedas", ana, bruno);
		Jogo jogo2 = jogoAntigo("Derruba barreiras", carla, ana);
		when(dao.emAndamento()).thenReturn(List.of(jogo1, jogo2));

		finalizador.finaliza();

		InOrder ordem = inOrder(dao, sms);
		ordem.verify(dao).atualiza(jogo1);
		ordem.verify(sms).envia(eq(ana), anyString());
		ordem.verify(dao).atualiza(jogo2);
		ordem.verify(sms).envia(eq(carla), anyString());
		assertEquals(2, finalizador.getTotalFinalizados());
	}

	@Test
	@DisplayName("No momento do salvamento o jogo já está finalizado, com vencedor, e nenhum SMS saiu")
	public void deveSalvarJogoFinalizadoComVencedor() {
		Jogo jogo = jogoAntigo("Cata moedas", ana, bruno);
		when(dao.emAndamento()).thenReturn(List.of(jogo));

		// "espião" do momento exato da gravação
		doAnswer(invocacao -> {
			Jogo salvo = invocacao.getArgument(0);
			assertTrue(salvo.isFinalizado());
			assertEquals(ana, salvo.getVencedor());
			verifyNoInteractions(sms); // ainda não pode ter enviado SMS
			return null;
		}).when(dao).atualiza(any(Jogo.class));

		finalizador.finaliza();

		verify(dao).atualiza(jogo);
		verify(sms).envia(eq(ana), anyString());
	}

	@Test
	@DisplayName("Se falhar ao salvar, o SMS NUNCA é enviado")
	public void naoDeveEnviarSmsSeFalharAoSalvar() {
		Jogo jogo = jogoAntigo("Cata moedas", ana, bruno);
		when(dao.emAndamento()).thenReturn(List.of(jogo));
		doThrow(new RuntimeException("Banco fora do ar")).when(dao).atualiza(jogo);

		finalizador.finaliza();

		verify(dao).atualiza(jogo);
		verifyNoInteractions(sms);
		assertEquals(0, finalizador.getTotalFinalizados());
		assertEquals(1, finalizador.getTotalDeFalhas());
	}

	@Test
	@DisplayName("Falha em um jogo não impede os outros, mas o jogo que falhou não gera SMS")
	public void falhaEmUmJogoNaoAfetaOsOutros() {
		Jogo comFalha = jogoAntigo("Cata moedas", ana, bruno);
		Jogo comSucesso = jogoAntigo("Derruba barreiras", carla, bruno);
		when(dao.emAndamento()).thenReturn(List.of(comFalha, comSucesso));
		doThrow(new RuntimeException("Timeout")).when(dao).atualiza(comFalha);

		finalizador.finaliza();

		verify(sms, never()).envia(eq(ana), anyString());
		verify(sms).envia(eq(carla), anyString());
		assertEquals(1, finalizador.getTotalFinalizados());
		assertEquals(1, finalizador.getTotalDeFalhas());
	}

	@Test
	@DisplayName("Jogos recentes não são finalizados, salvos nem notificados")
	public void naoDeveFinalizarJogosRecentes() {
		Calendar ontem = Calendar.getInstance();
		ontem.add(Calendar.DAY_OF_MONTH, -1);
		Jogo recente = new CriadorDeJogo().para("Quiz").naData(ontem)
				.resultado(ana, 10.0).constroi();
		when(dao.emAndamento()).thenReturn(List.of(recente));

		finalizador.finaliza();

		assertFalse(recente.isFinalizado());
		verify(dao, never()).atualiza(any(Jogo.class));
		verifyNoInteractions(sms);
	}

	@Test
	@DisplayName("Sem jogos em andamento, só consulta a base e não envia nada")
	public void semJogosNaoDeveFazerNada() {
		when(dao.emAndamento()).thenReturn(Collections.emptyList());

		finalizador.finaliza();

		verify(dao).emAndamento();
		verifyNoMoreInteractions(dao);
		verifyNoInteractions(sms);
		assertEquals(0, finalizador.getTotalFinalizados());
	}

	@Test
	@DisplayName("Jogo sem resultados é finalizado e salvo, mas sem vencedor não há SMS")
	public void jogoSemResultadosNaoGeraSms() {
		Jogo vazio = new CriadorDeJogo().para("Sem participantes").naData(semanaPassada).constroi();
		when(dao.emAndamento()).thenReturn(List.of(vazio));

		finalizador.finaliza();

		assertTrue(vazio.isFinalizado());
		assertNull(vazio.getVencedor());
		verify(dao).atualiza(vazio);
		verifyNoInteractions(sms);
	}

	@Test
	@DisplayName("A mensagem do SMS informa o vencedor e o jogo")
	public void mensagemDoSmsInformaVitoria() {
		Jogo jogo = jogoAntigo("Cata moedas", ana, bruno);
		when(dao.emAndamento()).thenReturn(List.of(jogo));

		finalizador.finaliza();

		ArgumentCaptor<String> mensagem = ArgumentCaptor.forClass(String.class);
		verify(sms).envia(eq(ana), mensagem.capture());
		assertEquals("Parabéns, Ana! Você venceu o jogo 'Cata moedas'.", mensagem.getValue());
	}
}

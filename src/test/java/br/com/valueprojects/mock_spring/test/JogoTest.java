package br.com.valueprojects.mock_spring.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Calendar;

import org.junit.jupiter.api.Test;

import br.com.valueprojects.mock_spring.builder.CriadorDeJogo;
import br.com.valueprojects.mock_spring.model.Jogo;
import br.com.valueprojects.mock_spring.model.Participante;
import br.com.valueprojects.mock_spring.model.Resultado;

public class JogoTest {

	@Test
	public void deveTerJogoComUnicoParticipante() {
		Jogo jogo = new Jogo("Jogo de corrida");
		assertEquals(0, jogo.getResultados().size());

		jogo.anota(new Resultado(new Participante("Leonardo"), 150));

		assertEquals(1, jogo.getResultados().size());

		assertEquals(150.0, jogo.getResultados().get(0).getMetrica(), 0.00001);
	}

	@Test
	public void deveTerVariosResultados() {
		Jogo jogo = new CriadorDeJogo()
				.para("Cata moedas")
				.resultado(new Participante("Nelson"), 150.0)
				.resultado(new Participante("Pedro"), 200.0)
				.constroi();

		assertEquals(2, jogo.getResultados().size());
		assertEquals(150.0, jogo.getResultados().get(0).getMetrica(), 0.00001);
		assertEquals(200.0, jogo.getResultados().get(1).getMetrica(), 0.00001);
	}

	@Test
	public void naoDeveAceitarDoisResultadosDoMesmoParticipante() {

		Jogo jogo = new Jogo("Caça peças");
		Participante leonardo = new Participante("Leonardo");

		jogo.anota(new Resultado(leonardo, 500.0));
		// deve ser ignorado
		jogo.anota(new Resultado(leonardo, 600.0));

		assertEquals(1, jogo.getResultados().size());
		assertEquals(500, jogo.getResultados().get(0).getMetrica(), 0.00001);
	}

	@Test
	public void naoDeveAceitarMaisDeCincoResultadosDoMesmoParticipante() {
		Participante ana = new Participante("Ana");
		Participante bia = new Participante("Bia");
		Jogo jogo = new Jogo("Maratona");

		for (int i = 0; i < 6; i++) {
			jogo.anota(new Resultado(ana, i));
			jogo.anota(new Resultado(bia, i));
		}

		// 5 da Ana + 5 da Bia; o 6º de cada um é ignorado
		assertEquals(10, jogo.getResultados().size());
	}

	@Test
	public void resultadosNaoPodemSerAlteradosPorFora() {
		Jogo jogo = new Jogo("Corrida");
		assertThrows(UnsupportedOperationException.class,
				() -> jogo.getResultados().add(new Resultado(new Participante("X"), 1)));
	}

	@Test
	public void deveGuardarDadosDoJogo() {
		Calendar data = Calendar.getInstance();
		data.set(2020, Calendar.JANUARY, 10);
		Participante vencedor = new Participante("Ana");

		Jogo jogo = new Jogo("Xadrez", data);
		jogo.setId(7);
		assertNull(jogo.getVencedor());
		assertFalse(jogo.isFinalizado());

		jogo.setVencedor(vencedor);
		jogo.finaliza();

		assertEquals(7, jogo.getId());
		assertEquals("Xadrez", jogo.getDescricao());
		assertEquals(data, jogo.getData());
		assertNotSame(data, jogo.getData()); // devolve uma cópia (proteção do estado interno)
		assertEquals(vencedor, jogo.getVencedor());
		assertTrue(jogo.isFinalizado());

		Calendar outra = Calendar.getInstance();
		jogo.setData(outra);
		assertEquals(outra, jogo.getData());
	}
}

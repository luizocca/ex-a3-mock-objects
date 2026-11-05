package br.com.valueprojects.mock_spring.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Calendar;

import org.junit.jupiter.api.Test;

import br.com.valueprojects.mock_spring.builder.CriadorDeJogo;
import br.com.valueprojects.mock_spring.model.Jogo;
import br.com.valueprojects.mock_spring.model.Pagamento;
import br.com.valueprojects.mock_spring.model.Participante;
import infra.JogoDaoFalso;

/** Testes das classes de apoio, necessários para fechar 100% de cobertura no JaCoCo. */
public class ModeloTest {

	@Test
	public void participanteEqualsEHashCode() {
		Participante ana = new Participante(1, "Ana");

		assertEquals(ana, ana);
		assertEquals(ana, new Participante(1, "Ana"));
		assertEquals(ana.hashCode(), new Participante(1, "Ana").hashCode());
		assertNotEquals(ana, null);
		assertNotEquals(ana, "Ana");
		assertNotEquals(ana, new Participante(2, "Ana"));
		assertNotEquals(ana, new Participante(1, "Bia"));
		assertNotEquals(ana, new Participante(1, null));
		assertNotEquals(new Participante(1, null), ana);
		assertEquals(new Participante(1, null), new Participante(1, null));
		assertEquals(0, new Participante("Ana").getId());
		assertEquals("Ana", ana.getNome());
	}

	@Test
	public void pagamentoGuardaValorEData() {
		Calendar data = Calendar.getInstance();
		Pagamento pagamento = new Pagamento(150.0, data);

		assertEquals(150.0, pagamento.getValor(), 0.00001);
		assertSame(data, pagamento.getData());
	}

	@Test
	public void criadorDeJogoMontaJogoCompleto() {
		CriadorDeJogo criador = new CriadorDeJogo().para("Quiz").comId(42);
		assertFalse(criador.isFinalizado());

		criador.finaliza();

		assertTrue(criador.isFinalizado());
		assertEquals(42, criador.getId());
		assertEquals(42, criador.constroi().getId());
	}

	@Test
	public void daoFalsoSeparaJogosFinalizadosDosEmAndamento() {
		JogoDaoFalso dao = new JogoDaoFalso();
		Jogo emAndamento = new Jogo("Em andamento");
		Jogo finalizado = new Jogo("Finalizado");
		finalizado.finaliza();

		dao.salva(emAndamento);
		dao.salva(finalizado);
		dao.atualiza(emAndamento); // não faz nada: limitação do DAO falso

		assertTrue(dao.emAndamento().contains(emAndamento));
		assertFalse(dao.emAndamento().contains(finalizado));
		assertTrue(dao.finalizados().contains(finalizado));
		assertFalse(dao.finalizados().contains(emAndamento));
	}
}

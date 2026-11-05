package br.com.valueprojects.mock_spring.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Calendar;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

import br.com.valueprojects.mock_spring.builder.CriadorDeJogo;
import br.com.valueprojects.mock_spring.model.Jogo;
import br.com.valueprojects.mock_spring.model.Participante;

/**
 * Prática 3 - @DataJpaTest / teste de Repository.
 *
 * Sobe SOMENTE a camada JPA: entidades, repositories, Hibernate e um H2 em memória.
 * Cada teste roda numa transação que sofre ROLLBACK no final -> base sempre limpa.
 * Aqui NÃO usamos mock: queremos testar o SQL/mapeamento de verdade.
 */
@DataJpaTest
@Import(PersistenciaJpa.class)
class JogoRepositoryTest {

	@Autowired
	private JogoRepository repository;

	@Autowired
	private PersistenciaJpa persistencia;

	@Autowired
	private TestEntityManager em;

	/** Força o Hibernate a gravar e esquecer o cache, para a leitura vir mesmo do banco. */
	private void gravaELimpaCache() {
		em.flush();
		em.clear();
	}

	@Test
	void deveSalvarJogoComResultadosEParticipantesEmCascata() {
		Jogo jogo = new CriadorDeJogo().para("Cata moedas")
				.resultado(new Participante("Ana"), 150.0)
				.resultado(new Participante("Bruno"), 200.0)
				.constroi();

		Jogo salvo = repository.save(jogo);
		gravaELimpaCache();

		Jogo doBanco = repository.findById(salvo.getId()).orElseThrow();
		assertNotSame(jogo, doBanco);
		assertNotEquals(0, doBanco.getId());
		assertEquals("Cata moedas", doBanco.getDescricao());
		assertEquals(2, doBanco.getResultados().size());
		assertEquals("Ana", doBanco.getResultados().get(0).getParticipante().getNome()); // ordem preservada
		assertEquals(200.0, doBanco.getResultados().get(1).getMetrica(), 0.0001);
	}

	@Test
	void deveSepararJogosEmAndamentoDosFinalizados() {
		Jogo emAndamento = repository.save(new Jogo("Em andamento"));
		Jogo finalizado = new Jogo("Finalizado");
		finalizado.finaliza();
		repository.save(finalizado);
		gravaELimpaCache();

		List<Jogo> abertos = repository.findByFinalizadoFalse();
		List<Jogo> fechados = repository.findByFinalizadoTrue();

		assertEquals(1, abertos.size());
		assertEquals(emAndamento.getId(), abertos.get(0).getId());
		assertEquals(1, fechados.size());
		assertEquals(1, repository.countByFinalizadoFalse());
	}

	@Test
	void adaptadorJpaDeveAtualizarJogoFinalizadoComVencedor() {
		Participante ana = new Participante("Ana");
		Jogo jogo = repository.save(new CriadorDeJogo().para("Xadrez")
				.resultado(ana, 10.0).resultado(new Participante("Bia"), 5.0).constroi());
		gravaELimpaCache();

		// usa a MESMA interface que o FinalizaJogo usa
		Jogo carregado = persistencia.emAndamento().get(0);
		carregado.finaliza();
		carregado.setVencedor(carregado.getResultados().get(0).getParticipante());
		persistencia.atualiza(carregado);
		gravaELimpaCache();

		Jogo doBanco = repository.findById(jogo.getId()).orElseThrow();
		assertTrue(doBanco.isFinalizado());
		assertEquals("Ana", doBanco.getVencedor().getNome());
		assertTrue(persistencia.emAndamento().isEmpty());
	}

	@Test
	void devePersistirDataDoJogo() {
		Calendar data = Calendar.getInstance();
		data.set(2020, Calendar.MARCH, 15, 10, 0, 0);
		data.set(Calendar.MILLISECOND, 0);
		Jogo salvo = repository.save(new Jogo("Antigo", data));
		gravaELimpaCache();

		Calendar lida = repository.findById(salvo.getId()).orElseThrow().getData();
		assertEquals(data.getTimeInMillis(), lida.getTimeInMillis());
	}
}

package br.com.valueprojects.mock_spring.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Calendar;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.valueprojects.mock_spring.builder.CriadorDeJogo;
import br.com.valueprojects.mock_spring.model.Jogo;
import br.com.valueprojects.mock_spring.model.Participante;
import br.com.valueprojects.mock_spring.repository.JogoRepository;
import infra.EnviadorDeSms;
import infra.PersistenciaDeJogos;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

/**
 * Teste unitário do service: nenhuma parte do Spring é carregada.
 * Repository, persistência e SMS são mocks (@Mock); métricas usam um registry em memória.
 */
@ExtendWith(MockitoExtension.class)
class JogoServiceTest {

	@Mock
	private JogoRepository repository;
	@Mock
	private PersistenciaDeJogos persistencia;
	@Mock
	private EnviadorDeSms sms;

	private SimpleMeterRegistry metricas;
	private JogoService service;

	@BeforeEach
	void setUp() {
		metricas = new SimpleMeterRegistry();
		service = new JogoService(repository, persistencia, sms, metricas);
	}

	@Test
	void criarComDataDeveSalvarNaDataInformadaEContarMetrica() {
		when(repository.save(any(Jogo.class))).thenAnswer(inv -> inv.getArgument(0));

		Jogo criado = service.criar("Cata moedas", LocalDate.of(2026, 10, 1));

		assertEquals("Cata moedas", criado.getDescricao());
		assertEquals(2026, criado.getData().get(Calendar.YEAR));
		assertEquals(Calendar.OCTOBER, criado.getData().get(Calendar.MONTH));
		assertEquals(1.0, metricas.get("jogos.criados").counter().count());
	}

	@Test
	void criarSemDataDeveUsarHoje() {
		when(repository.save(any(Jogo.class))).thenAnswer(inv -> inv.getArgument(0));

		Jogo criado = service.criar("Quiz", null);

		assertEquals(LocalDate.now().getYear(), criado.getData().get(Calendar.YEAR));
	}

	@Test
	void listarDeveDelegarAoRepository() {
		List<Jogo> jogos = List.of(new Jogo("A"));
		when(repository.findAll()).thenReturn(jogos);

		assertSame(jogos, service.listar());
	}

	@Test
	void buscarInexistenteDeveLancarExcecao() {
		when(repository.findById(9)).thenReturn(Optional.empty());

		assertThrows(JogoNaoEncontradoException.class, () -> service.buscar(9));
	}

	@Test
	void anotarResultadoDeNovoParticipante() {
		Jogo jogo = new Jogo("Xadrez");
		when(repository.findById(1)).thenReturn(Optional.of(jogo));
		when(repository.save(jogo)).thenReturn(jogo);

		service.anotarResultado(1, "Ana", 10.0);

		assertEquals(1, jogo.getResultados().size());
		assertEquals("Ana", jogo.getResultados().get(0).getParticipante().getNome());
	}

	@Test
	void anotarResultadoDeveReaproveitarParticipanteExistente() {
		Participante ana = new Participante(7, "Ana");
		Jogo jogo = new CriadorDeJogo().para("Xadrez")
				.resultado(ana, 10.0)
				.resultado(new Participante(8, "Bia"), 5.0)
				.constroi();
		when(repository.findById(1)).thenReturn(Optional.of(jogo));
		when(repository.save(jogo)).thenReturn(jogo);

		service.anotarResultado(1, "ana", 20.0);

		assertSame(ana, jogo.getResultados().get(2).getParticipante());
	}

	@Test
	void julgarDeveRetornarPrimeiroUltimoEVencedor() {
		Jogo jogo = new CriadorDeJogo().para("Xadrez").comId(1)
				.resultado(new Participante("Ana"), 10.0)
				.resultado(new Participante("Bia"), 30.0)
				.constroi();
		when(repository.findById(1)).thenReturn(Optional.of(jogo));

		Julgamento julgamento = service.julgar(1);

		assertEquals(new Julgamento(1, 30.0, 10.0, "Bia"), julgamento);
	}

	@Test
	void finalizarDeveSalvarAntesDoSmsEContarMetrica() {
		Calendar antiga = Calendar.getInstance();
		antiga.add(Calendar.DAY_OF_MONTH, -30);
		Participante ana = new Participante("Ana");
		Jogo jogo = new CriadorDeJogo().para("Cata moedas").naData(antiga)
				.resultado(ana, 50.0).constroi();
		when(persistencia.emAndamento()).thenReturn(List.of(jogo));

		Finalizacao resultado = service.finalizarJogosDaSemanaAnterior();

		assertEquals(new Finalizacao(1, 0), resultado);
		InOrder ordem = inOrder(persistencia, sms);
		ordem.verify(persistencia).atualiza(jogo);
		ordem.verify(sms).envia(eq(ana), anyString());
		assertEquals(1.0, metricas.get("jogos.finalizados").counter().count());
		verify(repository, never()).save(any()); // quem salva é a persistência, não o service
	}

	@Test
	void gaugeDeJogosEmAndamentoConsultaORepository() {
		when(repository.countByFinalizadoFalse()).thenReturn(4L);

		assertEquals(4.0, metricas.get("jogos.em_andamento").gauge().value());
	}

	@Test
	void criarDeveEnviarParaORepositoryOJogoMontado() {
		when(repository.save(any(Jogo.class))).thenAnswer(inv -> inv.getArgument(0));
		ArgumentCaptor<Jogo> captor = ArgumentCaptor.forClass(Jogo.class);

		service.criar("Corrida", null);

		verify(repository).save(captor.capture());
		assertEquals("Corrida", captor.getValue().getDescricao());
	}
}

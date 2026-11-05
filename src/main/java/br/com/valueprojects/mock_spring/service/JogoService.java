package br.com.valueprojects.mock_spring.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.GregorianCalendar;
import java.util.List;

import org.springframework.stereotype.Service;

import br.com.valueprojects.mock_spring.model.FinalizaJogo;
import br.com.valueprojects.mock_spring.model.Jogo;
import br.com.valueprojects.mock_spring.model.Juiz;
import br.com.valueprojects.mock_spring.model.Participante;
import br.com.valueprojects.mock_spring.model.Resultado;
import br.com.valueprojects.mock_spring.repository.JogoRepository;
import infra.EnviadorDeSms;
import infra.PersistenciaDeJogos;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Camada de serviço: orquestra repository, regras de negócio e métricas.
 * Todas as dependências chegam pelo construtor (injeção de dependência),
 * por isso o teste unitário consegue trocá-las por mocks.
 */
@Service
public class JogoService {

	private final JogoRepository repository;
	private final PersistenciaDeJogos persistencia;
	private final EnviadorDeSms sms;
	private final Counter jogosCriados;
	private final Counter jogosFinalizados;

	public JogoService(JogoRepository repository, PersistenciaDeJogos persistencia, EnviadorDeSms sms,
			MeterRegistry registry) {
		this.repository = repository;
		this.persistencia = persistencia;
		this.sms = sms;
		this.jogosCriados = Counter.builder("jogos.criados")
				.description("Jogos cadastrados pela API")
				.register(registry);
		this.jogosFinalizados = Counter.builder("jogos.finalizados")
				.description("Jogos finalizados e salvos com vencedor")
				.register(registry);
		Gauge.builder("jogos.em_andamento", repository, JogoRepository::countByFinalizadoFalse)
				.description("Jogos ainda não finalizados")
				.register(registry);
	}

	public Jogo criar(String descricao, LocalDate data) {
		Jogo jogo = (data == null)
				? new Jogo(descricao)
				: new Jogo(descricao, GregorianCalendar.from(data.atStartOfDay(ZoneId.systemDefault())));
		Jogo salvo = repository.save(jogo);
		jogosCriados.increment();
		return salvo;
	}

	public List<Jogo> listar() {
		return repository.findAll();
	}

	public Jogo buscar(int id) {
		return repository.findById(id).orElseThrow(() -> new JogoNaoEncontradoException(id));
	}

	public Jogo anotarResultado(int id, String nomeParticipante, double metrica) {
		Jogo jogo = buscar(id);
		// reaproveita o participante já existente no jogo (mesmo nome) para a regra de "não repetir em sequência"
		Participante participante = jogo.getResultados().stream()
				.map(Resultado::getParticipante)
				.filter(p -> p.getNome().equalsIgnoreCase(nomeParticipante))
				.findFirst()
				.orElseGet(() -> new Participante(nomeParticipante));
		jogo.anota(new Resultado(participante, metrica));
		return repository.save(jogo);
	}

	public Julgamento julgar(int id) {
		Jogo jogo = buscar(id);
		Juiz juiz = new Juiz();
		juiz.julga(jogo);
		return new Julgamento(jogo.getId(), juiz.getPrimeiroColocado(), juiz.getUltimoColocado(),
				juiz.getVencedor().getNome());
	}

	public Finalizacao finalizarJogosDaSemanaAnterior() {
		FinalizaJogo finalizador = new FinalizaJogo(persistencia, sms);
		finalizador.finaliza();
		jogosFinalizados.increment(finalizador.getTotalFinalizados());
		return new Finalizacao(finalizador.getTotalFinalizados(), finalizador.getTotalDeFalhas());
	}
}

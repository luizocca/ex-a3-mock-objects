package br.com.valueprojects.mock_spring.repository;

import java.util.List;

import org.springframework.stereotype.Component;

import br.com.valueprojects.mock_spring.model.Jogo;
import infra.PersistenciaDeJogos;

/**
 * Adaptador: permite que o mesmo FinalizaJogo (regra de negócio pura)
 * use o banco via JPA, sem saber que existe Spring ou Hibernate.
 */
@Component
public class PersistenciaJpa implements PersistenciaDeJogos {

	private final JogoRepository repository;

	public PersistenciaJpa(JogoRepository repository) {
		this.repository = repository;
	}

	@Override
	public List<Jogo> emAndamento() {
		return repository.findByFinalizadoFalse();
	}

	@Override
	public void atualiza(Jogo jogo) {
		repository.save(jogo);
	}
}

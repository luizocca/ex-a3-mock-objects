package infra;

import java.util.List;

import br.com.valueprojects.mock_spring.model.Jogo;

/**
 * Abstração da persistência usada pelo FinalizaJogo.
 *
 * Com esta interface o FinalizaJogo deixa de depender de uma classe concreta
 * (JogoDao/MySQL) e passa a aceitar qualquer implementação: o DAO real,
 * o DAO falso, um mock do Mockito ou o adaptador JPA (PersistenciaJpa).
 */
public interface PersistenciaDeJogos {

	List<Jogo> emAndamento();

	void atualiza(Jogo jogo);
}

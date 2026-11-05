package infra;

import java.util.ArrayList;
import java.util.List;

import br.com.valueprojects.mock_spring.model.Jogo;

public class JogoDaoFalso implements PersistenciaDeJogos {

	private static final List<Jogo> Jogos = new ArrayList<>();

	public void salva(Jogo jogo) {
		Jogos.add(jogo);
	}

	public List<Jogo> finalizados() {

		List<Jogo> selecionados = new ArrayList<>();
		for (Jogo jogo : Jogos) {
			if (jogo.isFinalizado()) selecionados.add(jogo);
		}

		return selecionados;
	}

	@Override
	public List<Jogo> emAndamento() {

		List<Jogo> selecionados = new ArrayList<>();
		for (Jogo jogo : Jogos) {
			if (!jogo.isFinalizado()) selecionados.add(jogo);
		}

		return selecionados;
	}

	@Override
	public void atualiza(Jogo jogo) { /* sem ação! */ }
}

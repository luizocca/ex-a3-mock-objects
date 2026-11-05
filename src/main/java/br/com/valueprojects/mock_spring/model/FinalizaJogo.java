package br.com.valueprojects.mock_spring.model;

import java.util.Calendar;
import java.util.List;

import infra.EnviadorDeSms;
import infra.PersistenciaDeJogos;

/**
 * Regra de negócio (Prática 2):
 * 1. finaliza os jogos em andamento que começaram na semana anterior;
 * 2. identifica o vencedor de cada jogo;
 * 3. SALVA o jogo finalizado e o vencedor na base;
 * 4. SOMENTE DEPOIS de salvar com sucesso, envia o SMS ao vencedor.
 * Se o salvamento falhar, o SMS daquele jogo NUNCA é enviado.
 */
public class FinalizaJogo {

	private int total = 0;
	private int falhas = 0;
	private final PersistenciaDeJogos dao;
	private final EnviadorDeSms sms;

	public FinalizaJogo(PersistenciaDeJogos dao, EnviadorDeSms sms) {
		this.dao = dao;
		this.sms = sms;
	}

	public void finaliza() {
		List<Jogo> todosJogosEmAndamento = dao.emAndamento();

		for (Jogo jogo : todosJogosEmAndamento) {
			if (iniciouSemanaAnterior(jogo)) {
				finalizaSalvaENotifica(jogo);
			}
		}
	}

	private void finalizaSalvaENotifica(Jogo jogo) {
		jogo.finaliza();
		Participante vencedor = identificaVencedor(jogo);
		jogo.setVencedor(vencedor);

		try {
			dao.atualiza(jogo);
		} catch (RuntimeException e) {
			// não salvou -> não pode enviar SMS; segue para o próximo jogo
			falhas++;
			return;
		}

		total++;
		if (vencedor != null) {
			sms.envia(vencedor, mensagemDeVitoria(vencedor, jogo));
		}
	}

	private Participante identificaVencedor(Jogo jogo) {
		if (jogo.getResultados().isEmpty()) {
			return null; // jogo sem resultados não tem vencedor
		}
		Juiz juiz = new Juiz();
		juiz.julga(jogo);
		return juiz.getVencedor();
	}

	private String mensagemDeVitoria(Participante vencedor, Jogo jogo) {
		return "Parabéns, " + vencedor.getNome() + "! Você venceu o jogo '" + jogo.getDescricao() + "'.";
	}

	private boolean iniciouSemanaAnterior(Jogo jogo) {
		return diasEntre(jogo.getData(), Calendar.getInstance()) >= 7;
	}

	private int diasEntre(Calendar inicio, Calendar fim) {
		Calendar data = (Calendar) inicio.clone();
		int diasNoIntervalo = 0;
		while (data.before(fim)) {
			data.add(Calendar.DAY_OF_MONTH, 1);
			diasNoIntervalo++;
		}

		return diasNoIntervalo;
	}

	public int getTotalFinalizados() {
		return total;
	}

	/** Quantidade de jogos que não puderam ser salvos (e por isso não geraram SMS). */
	public int getTotalDeFalhas() {
		return falhas;
	}
}

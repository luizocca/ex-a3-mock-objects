package infra;

import br.com.valueprojects.mock_spring.model.Participante;

/**
 * Serviço externo de envio de SMS (Prática 2).
 *
 * Nos testes ele é sempre substituído por um mock, para que nenhum SMS real
 * seja enviado e para podermos verificar SE, QUANDO e EM QUE ORDEM foi chamado.
 */
public interface EnviadorDeSms {

	void envia(Participante destinatario, String mensagem);
}

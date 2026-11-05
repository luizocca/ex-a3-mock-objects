package br.com.valueprojects.mock_spring.sms;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import br.com.valueprojects.mock_spring.model.Participante;
import infra.EnviadorDeSms;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Implementação "de mentira" do gateway de SMS: apenas registra no log
 * e incrementa a métrica sms_enviados_total (Prática 4).
 * Num sistema real, aqui ficaria a chamada para Twilio, Zenvia etc.
 */
@Component
public class SmsSimulado implements EnviadorDeSms {

	private static final Logger log = LoggerFactory.getLogger(SmsSimulado.class);

	private final Counter enviados;

	public SmsSimulado(MeterRegistry registry) {
		this.enviados = Counter.builder("sms.enviados")
				.description("SMS de vitória enviados aos vencedores")
				.register(registry);
	}

	@Override
	public void envia(Participante destinatario, String mensagem) {
		log.info("[SMS simulado] Para {}: {}", destinatario.getNome(), mensagem);
		enviados.increment();
	}
}

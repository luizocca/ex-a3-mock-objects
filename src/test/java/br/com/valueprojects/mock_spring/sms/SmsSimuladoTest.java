package br.com.valueprojects.mock_spring.sms;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import br.com.valueprojects.mock_spring.model.Participante;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

class SmsSimuladoTest {

	@Test
	void deveContarCadaSmsEnviado() {
		SimpleMeterRegistry registry = new SimpleMeterRegistry();
		SmsSimulado sms = new SmsSimulado(registry);

		sms.envia(new Participante("Ana"), "Parabéns!");
		sms.envia(new Participante("Bia"), "Parabéns!");

		assertEquals(2.0, registry.get("sms.enviados").counter().count());
	}
}

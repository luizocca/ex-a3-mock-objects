package br.com.valueprojects.mock_spring.integracao;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

import br.com.valueprojects.mock_spring.repository.JogoRepository;
import infra.EnviadorDeSms;

/**
 * Prática 3 - Teste de integração / API com mock.
 *
 * @SpringBootTest sobe a aplicação INTEIRA (controller + service + JPA + H2 + actuator).
 * Só o que é EXTERNO ao sistema (gateway de SMS) é trocado por mock com @MockBean,
 * para não enviar SMS de verdade e para verificarmos a chamada.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureObservability // em testes o Spring desliga o export de métricas; isto religa
class JogoApiIntegrationTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JogoRepository repository;

	@MockBean
	private EnviadorDeSms sms;

	@BeforeEach
	void limpaBase() {
		repository.deleteAll();
	}

	private int criaJogo(String descricao, LocalDate data) throws Exception {
		String json = mvc.perform(post("/jogos").contentType(MediaType.APPLICATION_JSON)
				.content("{\"descricao\":\"" + descricao + "\",\"data\":\"" + data + "\"}"))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(json, "$.id");
	}

	private void anota(int id, String participante, double metrica) throws Exception {
		mvc.perform(post("/jogos/" + id + "/resultados").contentType(MediaType.APPLICATION_JSON)
				.content("{\"participante\":\"" + participante + "\",\"metrica\":" + metrica + "}"))
				.andExpect(status().isOk());
	}

	@Test
	void fluxoCompletoFinalizaSalvaVencedorEEnviaSms() throws Exception {
		int antigo = criaJogo("Cata moedas", LocalDate.now().minusDays(10));
		anota(antigo, "Ana", 150);
		anota(antigo, "Bruno", 300);
		int recente = criaJogo("Quiz", LocalDate.now());
		anota(recente, "Carla", 10);

		mvc.perform(post("/jogos/" + antigo + "/julgar"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.vencedor").value("Bruno"));

		mvc.perform(post("/jogos/finalizar"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalFinalizados").value(1));

		// gravou no banco (H2) o jogo finalizado com o vencedor...
		mvc.perform(get("/jogos/" + antigo))
				.andExpect(jsonPath("$.finalizado").value(true))
				.andExpect(jsonPath("$.vencedor.nome").value("Bruno"));
		mvc.perform(get("/jogos/" + recente))
				.andExpect(jsonPath("$.finalizado").value(false));

		// ...e enviou o SMS somente ao vencedor do jogo antigo
		verify(sms).envia(argThat(p -> p.getNome().equals("Bruno")), anyString());
	}

	@Test
	void semJogosAntigosNaoEnviaSms() throws Exception {
		criaJogo("Quiz", LocalDate.now());

		mvc.perform(post("/jogos/finalizar"))
				.andExpect(jsonPath("$.totalFinalizados").value(0));

		verifyNoInteractions(sms);
	}

	@Test
	void jogoInexistenteRetorna404() throws Exception {
		mvc.perform(get("/jogos/123456")).andExpect(status().isNotFound());
	}

	@Test
	void prometheusExpoeMetricasDaAplicacao() throws Exception {
		criaJogo("Quiz", LocalDate.now());

		mvc.perform(get("/actuator/prometheus"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("jogos_criados_total")))
				.andExpect(content().string(containsString("jogos_em_andamento")))
				.andExpect(content().string(containsString("http_server_requests_seconds")));
	}
}

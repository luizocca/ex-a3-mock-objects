package br.com.valueprojects.mock_spring.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import br.com.valueprojects.mock_spring.builder.CriadorDeJogo;
import br.com.valueprojects.mock_spring.model.Jogo;
import br.com.valueprojects.mock_spring.model.Participante;
import br.com.valueprojects.mock_spring.service.Finalizacao;
import br.com.valueprojects.mock_spring.service.JogoNaoEncontradoException;
import br.com.valueprojects.mock_spring.service.JogoService;
import br.com.valueprojects.mock_spring.service.Julgamento;

/**
 * Prática 3 - MockMvc.
 *
 * @WebMvcTest sobe SOMENTE a camada web (controller, advice, JSON, validação).
 * Não sobe banco, service nem repository: o JogoService é substituído por um mock (@MockBean).
 * O MockMvc simula requisições HTTP sem abrir porta/servidor real.
 */
@WebMvcTest(JogoController.class)
class JogoControllerTest {

	@Autowired
	private MockMvc mvc;

	@MockBean
	private JogoService service;

	private Jogo jogoComId(int id, String descricao) {
		return new CriadorDeJogo().para(descricao).comId(id).constroi();
	}

	@Test
	void postDeveCriarJogoERetornar201() throws Exception {
		when(service.criar("Cata moedas", LocalDate.of(2026, 10, 1))).thenReturn(jogoComId(1, "Cata moedas"));

		mvc.perform(post("/jogos")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"descricao\":\"Cata moedas\",\"data\":\"2026-10-01\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.descricao").value("Cata moedas"))
				.andExpect(jsonPath("$.finalizado").value(false));
	}

	@Test
	void postSemDataDevePassarNullParaOService() throws Exception {
		when(service.criar(any(), isNull())).thenReturn(jogoComId(2, "Quiz"));

		mvc.perform(post("/jogos").contentType(MediaType.APPLICATION_JSON).content("{\"descricao\":\"Quiz\"}"))
				.andExpect(status().isCreated());

		verify(service).criar("Quiz", null);
	}

	@Test
	void postComDescricaoVaziaDeveRetornar400ESemChamarService() throws Exception {
		mvc.perform(post("/jogos").contentType(MediaType.APPLICATION_JSON).content("{\"descricao\":\"\"}"))
				.andExpect(status().isBadRequest());

		verifyNoInteractions(service); // a validação barrou antes de chegar no service
	}

	@Test
	void getDeveListarJogos() throws Exception {
		when(service.listar()).thenReturn(List.of(jogoComId(1, "A"), jogoComId(2, "B")));

		mvc.perform(get("/jogos"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[1].descricao").value("B"));
	}

	@Test
	void getPorIdInexistenteDeveRetornar404() throws Exception {
		when(service.buscar(99)).thenThrow(new JogoNaoEncontradoException(99));

		mvc.perform(get("/jogos/99"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Jogo 99 não encontrado"));
	}

	@Test
	void getPorIdDeveRetornarJogo() throws Exception {
		when(service.buscar(5)).thenReturn(jogoComId(5, "Xadrez"));

		mvc.perform(get("/jogos/5"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.descricao").value("Xadrez"));
	}

	@Test
	void postResultadoDeveAnotarNoJogo() throws Exception {
		Jogo jogo = new CriadorDeJogo().para("Xadrez").comId(5)
				.resultado(new Participante("Ana"), 10.0).constroi();
		when(service.anotarResultado(5, "Ana", 10.0)).thenReturn(jogo);

		mvc.perform(post("/jogos/5/resultados")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"participante\":\"Ana\",\"metrica\":10.0}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.resultados[0].participante.nome").value("Ana"))
				.andExpect(jsonPath("$.resultados[0].metrica").value(10.0));
	}

	@Test
	void postJulgarDeveRetornarPrimeiroEUltimo() throws Exception {
		when(service.julgar(5)).thenReturn(new Julgamento(5, 94.0, 90.0, "Maria"));

		mvc.perform(post("/jogos/5/julgar"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.primeiroColocado").value(94.0))
				.andExpect(jsonPath("$.ultimoColocado").value(90.0))
				.andExpect(jsonPath("$.vencedor").value("Maria"));
	}

	@Test
	void julgarSemResultadosDeveRetornar422() throws Exception {
		when(service.julgar(5)).thenThrow(new IllegalStateException("Sem resultados não há julgamento!"));

		mvc.perform(post("/jogos/5/julgar"))
				.andExpect(status().isUnprocessableEntity())
				.andExpect(jsonPath("$.detail").value("Sem resultados não há julgamento!"));
	}

	@Test
	void postFinalizarDeveRetornarTotal() throws Exception {
		when(service.finalizarJogosDaSemanaAnterior()).thenReturn(new Finalizacao(3, 0));

		mvc.perform(post("/jogos/finalizar"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalFinalizados").value(3))
				.andExpect(jsonPath("$.falhas").value(0));
	}
}

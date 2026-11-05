package br.com.valueprojects.mock_spring.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.valueprojects.mock_spring.model.Jogo;
import br.com.valueprojects.mock_spring.service.Finalizacao;
import br.com.valueprojects.mock_spring.service.JogoService;
import br.com.valueprojects.mock_spring.service.Julgamento;
import jakarta.validation.Valid;

/**
 * Controller "magro": só traduz HTTP <-> chamadas do service.
 * Toda regra fica no service/model, o que facilita testar o controller com MockMvc + service mockado.
 */
@RestController
@RequestMapping("/jogos")
public class JogoController {

	private final JogoService service;

	public JogoController(JogoService service) {
		this.service = service;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public Jogo criar(@Valid @RequestBody NovoJogoRequest request) {
		return service.criar(request.descricao(), request.data());
	}

	@GetMapping
	public List<Jogo> listar() {
		return service.listar();
	}

	@GetMapping("/{id}")
	public Jogo buscar(@PathVariable int id) {
		return service.buscar(id);
	}

	@PostMapping("/{id}/resultados")
	public Jogo anotarResultado(@PathVariable int id, @Valid @RequestBody NovoResultadoRequest request) {
		return service.anotarResultado(id, request.participante(), request.metrica());
	}

	@PostMapping("/{id}/julgar")
	public Julgamento julgar(@PathVariable int id) {
		return service.julgar(id);
	}

	@PostMapping("/finalizar")
	public Finalizacao finalizar() {
		return service.finalizarJogosDaSemanaAnterior();
	}
}

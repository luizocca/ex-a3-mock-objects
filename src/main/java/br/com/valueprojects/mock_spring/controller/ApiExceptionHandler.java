package br.com.valueprojects.mock_spring.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import br.com.valueprojects.mock_spring.service.JogoNaoEncontradoException;

/** Converte exceções em respostas HTTP padronizadas (RFC 7807 - Problem Details). */
@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(JogoNaoEncontradoException.class)
	public ProblemDetail naoEncontrado(JogoNaoEncontradoException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
	}

	/** Ex.: julgar um jogo sem resultados. */
	@ExceptionHandler(IllegalStateException.class)
	public ProblemDetail regraDeNegocio(IllegalStateException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
	}
}

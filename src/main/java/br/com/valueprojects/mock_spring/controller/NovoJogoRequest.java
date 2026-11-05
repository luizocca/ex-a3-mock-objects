package br.com.valueprojects.mock_spring.controller;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;

/** Corpo do POST /jogos. A data é opcional (padrão: hoje). */
public record NovoJogoRequest(@NotBlank String descricao, LocalDate data) {
}

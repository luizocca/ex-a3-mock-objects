package br.com.valueprojects.mock_spring.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Corpo do POST /jogos/{id}/resultados. */
public record NovoResultadoRequest(@NotBlank String participante, @NotNull Double metrica) {
}

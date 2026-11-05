package br.com.valueprojects.mock_spring.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.valueprojects.mock_spring.model.Jogo;

/**
 * Repository Spring Data JPA: as consultas são geradas a partir do nome do método.
 */
public interface JogoRepository extends JpaRepository<Jogo, Integer> {

	List<Jogo> findByFinalizadoFalse();

	List<Jogo> findByFinalizadoTrue();

	long countByFinalizadoFalse();
}

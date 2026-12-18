package br.com.marmitaos.repository;

import br.com.marmitaos.domain.CategoriaIngrediente;
import br.com.marmitaos.domain.Ingrediente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IngredienteRepository extends JpaRepository<Ingrediente, Long> {

    List<Ingrediente> findAllByUsuarioIdOrderByIdAsc(Long usuarioId);

    List<Ingrediente> findByUsuarioIdAndCategoriaOrderByIdAsc(Long usuarioId, CategoriaIngrediente categoria);

    Optional<Ingrediente> findByIdAndUsuarioId(Long id, Long usuarioId);
}

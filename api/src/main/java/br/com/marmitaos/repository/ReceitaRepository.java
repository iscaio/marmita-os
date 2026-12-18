package br.com.marmitaos.repository;

import br.com.marmitaos.domain.Receita;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReceitaRepository extends JpaRepository<Receita, Long> {

    List<Receita> findAllByUsuarioIdOrderByIdAsc(Long usuarioId);

    Optional<Receita> findByIdAndUsuarioId(Long id, Long usuarioId);
}

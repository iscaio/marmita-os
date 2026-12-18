package br.com.marmitaos.repository;

import br.com.marmitaos.domain.PerfilDieta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PerfilDietaRepository extends JpaRepository<PerfilDieta, Long> {

    Optional<PerfilDieta> findByUsuarioId(Long usuarioId);
}

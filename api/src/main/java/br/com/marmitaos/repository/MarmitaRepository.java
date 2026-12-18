package br.com.marmitaos.repository;

import br.com.marmitaos.domain.Marmita;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MarmitaRepository extends JpaRepository<Marmita, Long> {

    List<Marmita> findAllByUsuarioIdOrderByIdAsc(Long usuarioId);

    Optional<Marmita> findByIdAndUsuarioId(Long id, Long usuarioId);
}

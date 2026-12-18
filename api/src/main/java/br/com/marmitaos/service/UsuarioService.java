package br.com.marmitaos.service;

import br.com.marmitaos.domain.Usuario;
import br.com.marmitaos.exception.RecursoNaoEncontradoException;
import br.com.marmitaos.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Service dono da entidade {@link Usuario}: único ponto de acesso ao {@link UsuarioRepository}.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository repository;

    public Optional<Usuario> buscarPorEmail(String email) {
        return repository.findByEmail(email);
    }

    public Usuario buscarPorId(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id " + id));
    }

    public boolean existePorEmail(String email) {
        return repository.existsByEmail(email);
    }

    @Transactional
    public Usuario salvar(Usuario usuario) {
        return repository.save(usuario);
    }
}

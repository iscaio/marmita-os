package br.com.marmitaos.service;

import br.com.marmitaos.domain.Usuario;
import br.com.marmitaos.exception.RecursoNaoEncontradoException;
import br.com.marmitaos.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository repository;

    @InjectMocks
    private UsuarioService service;

    @Test
    void buscarPorEmailDeveRetornarOptionalDoRepository() {
        Usuario usuario = Usuario.builder().id(1L).nome("Caio").email("caio@teste.com").senha("hash").build();
        when(repository.findByEmail("caio@teste.com")).thenReturn(Optional.of(usuario));

        Optional<Usuario> resultado = service.buscarPorEmail("caio@teste.com");

        assertThat(resultado).isPresent();
        assertThat(resultado.get().getId()).isEqualTo(1L);
    }

    @Test
    void buscarPorIdDeveRetornarUsuario() {
        Usuario usuario = Usuario.builder().id(1L).nome("Caio").email("caio@teste.com").senha("hash").build();
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));

        assertThat(service.buscarPorId(1L).getEmail()).isEqualTo("caio@teste.com");
    }

    @Test
    void buscarPorIdDeveLancarRecursoNaoEncontradoQuandoNaoExiste() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarPorId(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("99");
    }

    @Test
    void existePorEmailDeveConsultarRepository() {
        when(repository.existsByEmail("caio@teste.com")).thenReturn(true);

        assertThat(service.existePorEmail("caio@teste.com")).isTrue();
    }

    @Test
    void salvarDevePersistirUsuario() {
        Usuario usuario = Usuario.builder().nome("Caio").email("caio@teste.com").senha("hash").build();
        when(repository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario salvo = inv.getArgument(0);
            salvo.setId(10L);
            return salvo;
        });

        Usuario salvo = service.salvar(usuario);

        assertThat(salvo.getId()).isEqualTo(10L);
        verify(repository).save(usuario);
    }
}

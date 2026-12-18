package br.com.marmitaos.service;

import br.com.marmitaos.domain.ObjetivoDieta;
import br.com.marmitaos.domain.PerfilDieta;
import br.com.marmitaos.domain.Usuario;
import br.com.marmitaos.dto.PerfilDietaRequest;
import br.com.marmitaos.dto.PerfilDietaResponse;
import br.com.marmitaos.exception.RecursoNaoEncontradoException;
import br.com.marmitaos.repository.PerfilDietaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PerfilDietaWriterTest {

    @Mock
    private PerfilDietaRepository repository;

    @Mock
    private UsuarioService usuarioService;

    @InjectMocks
    private PerfilDietaWriter writer;

    @Test
    void criarParaDeveCriarPerfilPadraoParaUsuario() {
        Usuario usuario = Usuario.builder().id(1L).nome("Caio").email("caio@teste.com").senha("hash").build();
        when(usuarioService.buscarPorId(1L)).thenReturn(usuario);
        when(repository.saveAndFlush(any(PerfilDieta.class))).thenAnswer(inv -> {
            PerfilDieta perfil = inv.getArgument(0);
            perfil.setId(1L);
            return perfil;
        });

        PerfilDietaResponse resposta = writer.criarPara(1L);

        assertThat(resposta.id()).isEqualTo(1L);
        assertThat(resposta.nome()).isEqualTo("Meu perfil");
        assertThat(resposta.objetivo()).isEqualTo(ObjetivoDieta.MANUTENCAO);
        assertThat(resposta.caloriasDiarias()).isEqualTo(2000);
        assertThat(resposta.proteinasDiarias()).isEqualTo(150);
        assertThat(resposta.refeicoesPorDia()).isEqualTo(4);
        assertThat(resposta.observacoes()).contains("Perfil padrão");
        verify(repository).saveAndFlush(any(PerfilDieta.class));
    }

    @Test
    void criarParaDeveLancarExcecaoQuandoUsuarioNaoExiste() {
        when(usuarioService.buscarPorId(99L))
                .thenThrow(new RecursoNaoEncontradoException("Usuário não encontrado com id 99"));

        assertThatThrownBy(() -> writer.criarPara(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("99");
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void atualizarParaDeveAtualizarPerfilExistente() {
        PerfilDieta existente = PerfilDieta.builder()
                .id(1L).nome("Meu perfil").objetivo(ObjetivoDieta.MANUTENCAO)
                .caloriasDiarias(2000).proteinasDiarias(150).refeicoesPorDia(4).build();
        PerfilDietaRequest request = new PerfilDietaRequest(
                "  Caio  ", ObjetivoDieta.GANHO, 2400, 160, 4, "  Foco em proteína  ");
        when(repository.findByUsuarioId(1L)).thenReturn(Optional.of(existente));
        when(repository.saveAndFlush(any(PerfilDieta.class))).thenAnswer(inv -> inv.getArgument(0));

        PerfilDietaResponse resposta = writer.atualizarPara(1L, request);

        assertThat(resposta.id()).isEqualTo(1L);
        assertThat(resposta.nome()).isEqualTo("Caio");
        assertThat(resposta.objetivo()).isEqualTo(ObjetivoDieta.GANHO);
        assertThat(resposta.caloriasDiarias()).isEqualTo(2400);
        assertThat(resposta.observacoes()).isEqualTo("Foco em proteína");
        verify(usuarioService, never()).buscarPorId(any());
        verify(repository).saveAndFlush(existente);
    }

    @Test
    void atualizarParaDeveCriarPerfilQuandoNaoExiste() {
        Usuario usuario = Usuario.builder().id(1L).nome("Caio").email("caio@teste.com").senha("hash").build();
        PerfilDietaRequest request = new PerfilDietaRequest(
                "Caio", ObjetivoDieta.DEFINICAO, 1800, 140, 5, null);
        when(repository.findByUsuarioId(1L)).thenReturn(Optional.empty());
        when(usuarioService.buscarPorId(1L)).thenReturn(usuario);
        when(repository.saveAndFlush(any(PerfilDieta.class))).thenAnswer(inv -> {
            PerfilDieta perfil = inv.getArgument(0);
            perfil.setId(7L);
            return perfil;
        });

        PerfilDietaResponse resposta = writer.atualizarPara(1L, request);

        assertThat(resposta.id()).isEqualTo(7L);
        assertThat(resposta.nome()).isEqualTo("Caio");
        assertThat(resposta.caloriasDiarias()).isEqualTo(1800);
        assertThat(resposta.observacoes()).isNull();
        verify(repository).saveAndFlush(any(PerfilDieta.class));
    }

    @Test
    void metodosDeEscritaDevemTerTransacaoRequeridaNovaParaPermitirRetry() throws Exception {
        for (String nome : new String[]{"criarPara", "atualizarPara"}) {
            Method metodo = java.util.Arrays.stream(PerfilDietaWriter.class.getMethods())
                    .filter(m -> m.getName().equals(nome))
                    .findFirst()
                    .orElseThrow();
            Transactional anotacao = metodo.getAnnotation(Transactional.class);

            assertThat(anotacao).as(nome).isNotNull();
            assertThat(anotacao.propagation()).as(nome).isEqualTo(Propagation.REQUIRES_NEW);
            assertThat(anotacao.readOnly()).as(nome).isFalse();
        }
    }
}

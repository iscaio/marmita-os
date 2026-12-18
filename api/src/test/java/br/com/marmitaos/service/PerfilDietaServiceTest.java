package br.com.marmitaos.service;

import br.com.marmitaos.domain.ObjetivoDieta;
import br.com.marmitaos.domain.PerfilDieta;
import br.com.marmitaos.dto.PerfilDietaRequest;
import br.com.marmitaos.dto.PerfilDietaResponse;
import br.com.marmitaos.repository.PerfilDietaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PerfilDietaServiceTest {

    @Mock
    private PerfilDietaRepository repository;

    @Mock
    private UsuarioAutenticadoProvider usuarioAutenticadoProvider;

    @Mock
    private PerfilDietaWriter perfilDietaWriter;

    @InjectMocks
    private PerfilDietaService service;

    @BeforeEach
    void configurarUsuarioAutenticado() {
        lenient().when(usuarioAutenticadoProvider.obterId()).thenReturn(1L);
    }

    @Test
    void obterAtualDeveRetornarResponseDoPerfilExistente() {
        when(repository.findByUsuarioId(1L)).thenReturn(Optional.of(
                perfil(1L, "Caio", ObjetivoDieta.GANHO, 3000, 200, 4, "Foco em proteína")));

        PerfilDietaResponse resposta = service.obterAtual();

        assertThat(resposta.id()).isEqualTo(1L);
        assertThat(resposta.nome()).isEqualTo("Caio");
        assertThat(resposta.objetivo()).isEqualTo(ObjetivoDieta.GANHO);
        assertThat(resposta.caloriasDiarias()).isEqualTo(3000);
        assertThat(resposta.proteinasDiarias()).isEqualTo(200);
        assertThat(resposta.refeicoesPorDia()).isEqualTo(4);
        assertThat(resposta.caloriasPorRefeicao()).isEqualTo(750.0);
        assertThat(resposta.proteinasPorRefeicao()).isEqualTo(50.0);
        assertThat(resposta.observacoes()).isEqualTo("Foco em proteína");
        verify(perfilDietaWriter, never()).criarPara(any());
    }

    @Test
    void obterAtualDeveCriarPerfilPadraoQuandoNaoExiste() {
        PerfilDieta padrao = perfil(1L, "Meu perfil", ObjetivoDieta.MANUTENCAO, 2000, 150, 4,
                "Perfil padrão criado automaticamente. Atualize com seus dados.");
        when(repository.findByUsuarioId(1L)).thenReturn(Optional.empty());
        when(perfilDietaWriter.criarPara(1L)).thenReturn(PerfilDietaResponse.from(padrao));

        PerfilDietaResponse resposta = service.obterAtual();

        assertThat(resposta.objetivo()).isEqualTo(ObjetivoDieta.MANUTENCAO);
        assertThat(resposta.caloriasPorRefeicao()).isEqualTo(500.0);
        assertThat(resposta.proteinasPorRefeicao()).isEqualTo(37.5);
        verify(perfilDietaWriter).criarPara(1L);
    }

    @Test
    void obterAtualDeveUsarPerfilCriadoConcorrentementeEmCasoDeCorrida() {
        PerfilDieta concorrente = perfil(2L, "Caio", ObjetivoDieta.GANHO, 2500, 170, 5, null);
        when(repository.findByUsuarioId(1L))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(concorrente));
        when(perfilDietaWriter.criarPara(1L)).thenThrow(new DataIntegrityViolationException("dup"));

        PerfilDietaResponse resposta = service.obterAtual();

        assertThat(resposta.id()).isEqualTo(2L);
        assertThat(resposta.nome()).isEqualTo("Caio");
    }

    @Test
    void atualizarAtualDeveDelegarAoWriterEmTransacaoPropria() {
        PerfilDietaRequest request = new PerfilDietaRequest(
                "Caio", ObjetivoDieta.GANHO, 2400, 160, 4, "Foco em proteína");
        PerfilDietaResponse esperado = PerfilDietaResponse.from(
                perfil(1L, "Caio", ObjetivoDieta.GANHO, 2400, 160, 4, "Foco em proteína"));
        when(perfilDietaWriter.atualizarPara(1L, request)).thenReturn(esperado);

        PerfilDietaResponse resposta = service.atualizarAtual(request);

        assertThat(resposta).isEqualTo(esperado);
        verify(perfilDietaWriter).atualizarPara(1L, request);
        verify(repository, never()).save(any());
    }

    @Test
    void atualizarAtualDeveRepetirUmaVezEmNovaTransacaoEmCasoDeCorrida() {
        PerfilDietaRequest request = new PerfilDietaRequest(
                "Caio", ObjetivoDieta.GANHO, 2800, 180, 4, "Treino pesado");
        PerfilDietaResponse esperado = PerfilDietaResponse.from(
                perfil(3L, "Caio", ObjetivoDieta.GANHO, 2800, 180, 4, "Treino pesado"));
        when(perfilDietaWriter.atualizarPara(eq(1L), eq(request)))
                .thenThrow(new DataIntegrityViolationException("dup"))
                .thenReturn(esperado);

        PerfilDietaResponse resposta = service.atualizarAtual(request);

        assertThat(resposta.id()).isEqualTo(3L);
        assertThat(resposta.caloriasDiarias()).isEqualTo(2800);
        verify(perfilDietaWriter, times(2)).atualizarPara(1L, request);
    }

    @Test
    void atualizarAtualDevePropagarExcecaoSeSegundaTentativaTambemFalhar() {
        PerfilDietaRequest request = new PerfilDietaRequest(
                "Caio", ObjetivoDieta.GANHO, 2800, 180, 4, "Treino pesado");
        when(perfilDietaWriter.atualizarPara(eq(1L), eq(request)))
                .thenThrow(new DataIntegrityViolationException("dup"))
                .thenThrow(new DataIntegrityViolationException("dup2"));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.atualizarAtual(request))
                .isInstanceOf(DataIntegrityViolationException.class);

        verify(perfilDietaWriter, times(2)).atualizarPara(1L, request);
    }

    private PerfilDieta perfil(Long id, String nome, ObjetivoDieta objetivo, int caloriasDiarias,
                               int proteinasDiarias, int refeicoesPorDia, String observacoes) {
        return PerfilDieta.builder()
                .id(id)
                .nome(nome)
                .objetivo(objetivo)
                .caloriasDiarias(caloriasDiarias)
                .proteinasDiarias(proteinasDiarias)
                .refeicoesPorDia(refeicoesPorDia)
                .observacoes(observacoes)
                .build();
    }
}

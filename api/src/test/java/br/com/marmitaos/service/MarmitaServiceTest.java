package br.com.marmitaos.service;

import br.com.marmitaos.domain.Marmita;
import br.com.marmitaos.dto.MarmitaRequest;
import br.com.marmitaos.dto.MarmitaResponse;
import br.com.marmitaos.exception.RecursoNaoEncontradoException;
import br.com.marmitaos.exception.RegraNegocioException;
import br.com.marmitaos.repository.MarmitaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MarmitaServiceTest {

    @Mock
    private MarmitaRepository repository;

    @Mock
    private UsuarioAutenticadoProvider usuarioAutenticadoProvider;

    @InjectMocks
    private MarmitaService service;

    @org.junit.jupiter.api.BeforeEach
    void configurarUsuarioAutenticado() {
        org.mockito.Mockito.lenient().when(usuarioAutenticadoProvider.obterId()).thenReturn(1L);
        org.mockito.Mockito.lenient().when(usuarioAutenticadoProvider.obter()).thenReturn(new br.com.marmitaos.domain.Usuario());
    }

    @Test
    void listarDeveCalcularCamposDerivados() {
        LocalDate hoje = LocalDate.now();
        Marmita estoqueBaixoEPertoDeVencer = Marmita.builder()
                .id(1L)
                .nome("Frango com arroz")
                .categoria("ALMOCO")
                .quantidade(2)
                .kcal(520.0)
                .proteina(42.0)
                .dataPreparo(hoje.minusDays(1))
                .validadeDias(4)
                .build();
        Marmita estoqueOkELonge = Marmita.builder()
                .id(2L)
                .nome("Sopa de legumes")
                .categoria("JANTAR")
                .quantidade(3)
                .kcal(300.0)
                .proteina(15.0)
                .dataPreparo(hoje)
                .validadeDias(10)
                .build();
        when(repository.findAllByUsuarioIdOrderByIdAsc(1L)).thenReturn(List.of(estoqueBaixoEPertoDeVencer, estoqueOkELonge));

        List<MarmitaResponse> respostas = service.listar();

        assertThat(respostas).hasSize(2);

        MarmitaResponse primeira = respostas.get(0);
        assertThat(primeira.id()).isEqualTo(1L);
        assertThat(primeira.dataValidade()).isEqualTo(hoje.plusDays(3));
        assertThat(primeira.diasParaVencer()).isEqualTo(3);
        assertThat(primeira.estoqueBaixo()).isTrue();
        assertThat(primeira.pertoDeVencer()).isTrue();

        MarmitaResponse segunda = respostas.get(1);
        assertThat(segunda.dataValidade()).isEqualTo(hoje.plusDays(10));
        assertThat(segunda.diasParaVencer()).isEqualTo(10);
        assertThat(segunda.estoqueBaixo()).isFalse();
        assertThat(segunda.pertoDeVencer()).isFalse();
    }

    @Test
    void buscarPorIdDeveRetornarMarmita() {
        LocalDate hoje = LocalDate.now();
        Marmita marmita = marmita(1L, 5, hoje, 5);
        when(repository.findByIdAndUsuarioId(1L, 1L)).thenReturn(Optional.of(marmita));

        MarmitaResponse resposta = service.buscarPorId(1L);

        assertThat(resposta.id()).isEqualTo(1L);
        assertThat(resposta.nome()).isEqualTo("Frango com arroz");
        assertThat(resposta.categoria()).isEqualTo("ALMOCO");
        assertThat(resposta.quantidade()).isEqualTo(5);
        assertThat(resposta.kcal()).isEqualTo(520.0);
        assertThat(resposta.proteina()).isEqualTo(42.0);
        assertThat(resposta.dataPreparo()).isEqualTo(hoje);
        assertThat(resposta.validadeDias()).isEqualTo(5);
    }

    @Test
    void buscarPorIdDeveLancarExcecaoQuandoNaoExiste() {
        when(repository.findByIdAndUsuarioId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarPorId(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("99");
    }

    @Test
    void criarDevePersistirEDevolverResponse() {
        LocalDate hoje = LocalDate.now();
        MarmitaRequest request = new MarmitaRequest(
                "  Lasanha  ", "JANTAR", 4, 650.0, 35.0, hoje, 6);
        when(repository.save(any(Marmita.class))).thenAnswer(inv -> {
            Marmita marmita = inv.getArgument(0);
            marmita.setId(10L);
            return marmita;
        });

        MarmitaResponse resposta = service.criar(request);

        assertThat(resposta.id()).isEqualTo(10L);
        assertThat(resposta.nome()).isEqualTo("Lasanha");
        assertThat(resposta.categoria()).isEqualTo("JANTAR");
        assertThat(resposta.quantidade()).isEqualTo(4);
        assertThat(resposta.dataValidade()).isEqualTo(hoje.plusDays(6));
        assertThat(resposta.diasParaVencer()).isEqualTo(6);
        assertThat(resposta.estoqueBaixo()).isFalse();
        assertThat(resposta.pertoDeVencer()).isFalse();
        verify(repository).save(any(Marmita.class));
    }

    @Test
    void atualizarDeveAlterarDados() {
        LocalDate hoje = LocalDate.now();
        Marmita existente = marmita(1L, 5, hoje, 5);
        MarmitaRequest request = new MarmitaRequest(
                "Frango grelhado", "JANTAR", 1, 400.0, 50.0, hoje, 2);
        when(repository.findByIdAndUsuarioId(1L, 1L)).thenReturn(Optional.of(existente));
        when(repository.save(any(Marmita.class))).thenAnswer(inv -> inv.getArgument(0));

        MarmitaResponse resposta = service.atualizar(1L, request);

        assertThat(resposta.nome()).isEqualTo("Frango grelhado");
        assertThat(resposta.categoria()).isEqualTo("JANTAR");
        assertThat(resposta.quantidade()).isEqualTo(1);
        assertThat(resposta.kcal()).isEqualTo(400.0);
        assertThat(resposta.proteina()).isEqualTo(50.0);
        assertThat(resposta.validadeDias()).isEqualTo(2);
        assertThat(resposta.dataValidade()).isEqualTo(hoje.plusDays(2));
        assertThat(resposta.estoqueBaixo()).isTrue();
        assertThat(resposta.pertoDeVencer()).isTrue();
    }

    @Test
    void atualizarDeveLancarExcecaoQuandoNaoExiste() {
        MarmitaRequest request = new MarmitaRequest(
                "X", "JANTAR", 1, 100.0, 10.0, LocalDate.now(), 1);
        when(repository.findByIdAndUsuarioId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.atualizar(99L, request))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void deletarDeveRemoverMarmita() {
        Marmita existente = marmita(1L, 5, LocalDate.now(), 5);
        when(repository.findByIdAndUsuarioId(1L, 1L)).thenReturn(Optional.of(existente));

        service.deletar(1L);

        verify(repository).delete(existente);
    }

    @Test
    void deletarDeveLancarExcecaoQuandoNaoExiste() {
        when(repository.findByIdAndUsuarioId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deletar(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        verify(repository, never()).delete(any());
    }

    @Test
    void incrementarDeveSomarUmNaQuantidade() {
        Marmita existente = marmita(1L, 2, LocalDate.now(), 5);
        when(repository.findByIdAndUsuarioId(1L, 1L)).thenReturn(Optional.of(existente));
        when(repository.save(any(Marmita.class))).thenAnswer(inv -> inv.getArgument(0));

        MarmitaResponse resposta = service.incrementar(1L);

        assertThat(resposta.quantidade()).isEqualTo(3);
        assertThat(resposta.estoqueBaixo()).isFalse();
        verify(repository).save(existente);
    }

    @Test
    void incrementarDeveLancarExcecaoQuandoNaoExiste() {
        when(repository.findByIdAndUsuarioId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.incrementar(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void decrementarDeveSubtrairUmDaQuantidade() {
        Marmita existente = marmita(1L, 3, LocalDate.now(), 5);
        when(repository.findByIdAndUsuarioId(1L, 1L)).thenReturn(Optional.of(existente));
        when(repository.save(any(Marmita.class))).thenAnswer(inv -> inv.getArgument(0));

        MarmitaResponse resposta = service.decrementar(1L);

        assertThat(resposta.quantidade()).isEqualTo(2);
        assertThat(resposta.estoqueBaixo()).isTrue();
        verify(repository).save(existente);
    }

    @Test
    void decrementarDevePermitirChegarAZero() {
        Marmita existente = marmita(1L, 1, LocalDate.now(), 5);
        when(repository.findByIdAndUsuarioId(1L, 1L)).thenReturn(Optional.of(existente));
        when(repository.save(any(Marmita.class))).thenAnswer(inv -> inv.getArgument(0));

        MarmitaResponse resposta = service.decrementar(1L);

        assertThat(resposta.quantidade()).isZero();
        assertThat(resposta.estoqueBaixo()).isTrue();
    }

    @Test
    void decrementarDeveLancarRegraDeNegocioQuandoEstoqueZerado() {
        Marmita existente = marmita(1L, 0, LocalDate.now(), 5);
        when(repository.findByIdAndUsuarioId(1L, 1L)).thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> service.decrementar(1L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("estoque já está zerado");
        assertThat(existente.getQuantidade()).isZero();
        verify(repository, never()).save(any());
    }

    @Test
    void decrementarDeveLancarExcecaoQuandoNaoExiste() {
        when(repository.findByIdAndUsuarioId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.decrementar(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        verify(repository, never()).save(any());
    }

    private Marmita marmita(Long id, int quantidade, LocalDate dataPreparo, int validadeDias) {
        return Marmita.builder()
                .id(id)
                .nome("Frango com arroz")
                .categoria("ALMOCO")
                .quantidade(quantidade)
                .kcal(520.0)
                .proteina(42.0)
                .dataPreparo(dataPreparo)
                .validadeDias(validadeDias)
                .build();
    }
}

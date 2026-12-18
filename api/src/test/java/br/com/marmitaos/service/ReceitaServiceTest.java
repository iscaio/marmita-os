package br.com.marmitaos.service;

import br.com.marmitaos.domain.Receita;
import br.com.marmitaos.dto.ReceitaRequest;
import br.com.marmitaos.dto.ReceitaResponse;
import br.com.marmitaos.exception.RecursoNaoEncontradoException;
import br.com.marmitaos.repository.ReceitaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReceitaServiceTest {

    @Mock
    private ReceitaRepository repository;

    @Mock
    private UsuarioAutenticadoProvider usuarioAutenticadoProvider;

    @InjectMocks
    private ReceitaService service;

    @org.junit.jupiter.api.BeforeEach
    void configurarUsuarioAutenticado() {
        org.mockito.Mockito.lenient().when(usuarioAutenticadoProvider.obterId()).thenReturn(1L);
        org.mockito.Mockito.lenient().when(usuarioAutenticadoProvider.obter()).thenReturn(new br.com.marmitaos.domain.Usuario());
    }

    @Test
    void listarDeveRetornarTodasAsReceitas() {
        when(repository.findAllByUsuarioIdOrderByIdAsc(1L)).thenReturn(List.of(
                receita(1L, "Frango grelhado com arroz", List.of("Peito de frango", "Arroz"), 600.0, 50.0, 2),
                receita(2L, "Omelete simples", List.of("Ovos", "Queijo"), 400.0, 20.0, 1)));

        List<ReceitaResponse> respostas = service.listar();

        assertThat(respostas).hasSize(2);
        assertThat(respostas.get(0).nome()).isEqualTo("Frango grelhado com arroz");
        assertThat(respostas.get(0).ingredientes()).containsExactly("Peito de frango", "Arroz");
        assertThat(respostas.get(1).nome()).isEqualTo("Omelete simples");
    }

    @Test
    void listarEntidadesDeveRetornarReceitasDoUsuarioAutenticado() {
        when(repository.findAllByUsuarioIdOrderByIdAsc(1L)).thenReturn(List.of(
                receita(1L, "Frango grelhado com arroz", List.of("Peito de frango", "Arroz"), 600.0, 50.0, 2)));

        List<Receita> entidades = service.listarEntidades();

        assertThat(entidades).hasSize(1);
        assertThat(entidades.get(0).getNome()).isEqualTo("Frango grelhado com arroz");
    }

    @Test
    void buscarPorIdDeveRetornarReceita() {
        when(repository.findByIdAndUsuarioId(1L, 1L)).thenReturn(Optional.of(
                receita(1L, "Frango grelhado com arroz", List.of("Peito de frango", "Arroz"), 600.0, 50.0, 2)));

        ReceitaResponse resposta = service.buscarPorId(1L);

        assertThat(resposta.id()).isEqualTo(1L);
        assertThat(resposta.nome()).isEqualTo("Frango grelhado com arroz");
        assertThat(resposta.ingredientes()).containsExactly("Peito de frango", "Arroz");
        assertThat(resposta.kcal()).isEqualTo(600.0);
        assertThat(resposta.proteina()).isEqualTo(50.0);
        assertThat(resposta.rendimento()).isEqualTo(2);
        assertThat(resposta.modoPreparo()).isEqualTo("Modo de preparo de Frango grelhado com arroz");
    }

    @Test
    void buscarPorIdDeveLancarExcecaoQuandoNaoExiste() {
        when(repository.findByIdAndUsuarioId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarPorId(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("99");
    }

    @Test
    void criarDeveNormalizarIngredientesETrimarCampos() {
        ReceitaRequest request = new ReceitaRequest(
                "  Lasanha de frango  ",
                List.of("  Massa  ", "", "   ", "Frango desfiado", "Molho de tomate "),
                650.0, 38.0, 4, "  Montar em camadas e assar.  ");
        when(repository.save(any(Receita.class))).thenAnswer(inv -> {
            Receita receita = inv.getArgument(0);
            receita.setId(10L);
            return receita;
        });

        ReceitaResponse resposta = service.criar(request);

        assertThat(resposta.id()).isEqualTo(10L);
        assertThat(resposta.nome()).isEqualTo("Lasanha de frango");
        assertThat(resposta.ingredientes()).containsExactly("Massa", "Frango desfiado", "Molho de tomate");
        assertThat(resposta.kcal()).isEqualTo(650.0);
        assertThat(resposta.proteina()).isEqualTo(38.0);
        assertThat(resposta.rendimento()).isEqualTo(4);
        assertThat(resposta.modoPreparo()).isEqualTo("Montar em camadas e assar.");
        verify(repository).save(any(Receita.class));
    }

    @Test
    void atualizarDeveSubstituirIngredientesEAlterarDados() {
        Receita existente = receita(1L, "Frango grelhado com arroz", List.of("Peito de frango", "Arroz"),
                600.0, 50.0, 2);
        ReceitaRequest request = new ReceitaRequest(
                "Frango com legumes",
                List.of(" Peito de frango ", "Brócolis", "  "),
                520.0, 45.0, 3, "Grelhar e servir.");
        when(repository.findByIdAndUsuarioId(1L, 1L)).thenReturn(Optional.of(existente));
        when(repository.save(any(Receita.class))).thenAnswer(inv -> inv.getArgument(0));

        ReceitaResponse resposta = service.atualizar(1L, request);

        assertThat(resposta.id()).isEqualTo(1L);
        assertThat(resposta.nome()).isEqualTo("Frango com legumes");
        assertThat(resposta.ingredientes()).containsExactly("Peito de frango", "Brócolis");
        assertThat(resposta.kcal()).isEqualTo(520.0);
        assertThat(resposta.proteina()).isEqualTo(45.0);
        assertThat(resposta.rendimento()).isEqualTo(3);
        assertThat(resposta.modoPreparo()).isEqualTo("Grelhar e servir.");
        assertThat(existente.getIngredientes()).containsExactly("Peito de frango", "Brócolis");
        verify(repository).save(existente);
    }

    @Test
    void atualizarDeveLancarExcecaoQuandoNaoExiste() {
        ReceitaRequest request = new ReceitaRequest(
                "Arroz", List.of("Arroz"), 200.0, 5.0, 1, "Cozinhar");
        when(repository.findByIdAndUsuarioId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.atualizar(99L, request))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("99");
        verify(repository, never()).save(any());
    }

    @Test
    void deletarDeveRemoverReceita() {
        Receita existente = receita(1L, "Frango grelhado com arroz", List.of("Peito de frango"), 600.0, 50.0, 2);
        when(repository.findByIdAndUsuarioId(1L, 1L)).thenReturn(Optional.of(existente));

        service.deletar(1L);

        verify(repository).delete(existente);
    }

    @Test
    void deletarDeveLancarExcecaoQuandoNaoExiste() {
        when(repository.findByIdAndUsuarioId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deletar(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("99");
        verify(repository, never()).delete(any());
    }

    private Receita receita(Long id, String nome, List<String> ingredientes,
                            double kcal, double proteina, int rendimento) {
        return Receita.builder()
                .id(id)
                .nome(nome)
                .ingredientes(new ArrayList<>(ingredientes))
                .kcal(kcal)
                .proteina(proteina)
                .rendimento(rendimento)
                .modoPreparo("Modo de preparo de " + nome)
                .build();
    }
}

package br.com.marmitaos.service;

import br.com.marmitaos.domain.CategoriaIngrediente;
import br.com.marmitaos.domain.Ingrediente;
import br.com.marmitaos.dto.IngredienteRequest;
import br.com.marmitaos.dto.IngredienteResponse;
import br.com.marmitaos.exception.RecursoNaoEncontradoException;
import br.com.marmitaos.repository.IngredienteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IngredienteServiceTest {

    @Mock
    private IngredienteRepository repository;

    @Mock
    private UsuarioAutenticadoProvider usuarioAutenticadoProvider;

    @InjectMocks
    private IngredienteService service;

    @org.junit.jupiter.api.BeforeEach
    void configurarUsuarioAutenticado() {
        org.mockito.Mockito.lenient().when(usuarioAutenticadoProvider.obterId()).thenReturn(1L);
        org.mockito.Mockito.lenient().when(usuarioAutenticadoProvider.obter()).thenReturn(new br.com.marmitaos.domain.Usuario());
    }

    @Test
    void listarSemFiltroDeveRetornarTodos() {
        when(repository.findAllByUsuarioIdOrderByIdAsc(1L)).thenReturn(List.of(
                ingrediente(1L, "Peito de frango", CategoriaIngrediente.PROTEINA, 500, "g"),
                ingrediente(2L, "Arroz", CategoriaIngrediente.CARBOIDRATO, 1000, "g")));

        List<IngredienteResponse> respostas = service.listar(null);

        assertThat(respostas).hasSize(2);
        assertThat(respostas.get(0).nome()).isEqualTo("Peito de frango");
        assertThat(respostas.get(1).nome()).isEqualTo("Arroz");
    }

    @Test
    void listarDeveFiltrarPorCategoria() {
        when(repository.findByUsuarioIdAndCategoriaOrderByIdAsc(1L, CategoriaIngrediente.PROTEINA)).thenReturn(List.of(
                ingrediente(1L, "Peito de frango", CategoriaIngrediente.PROTEINA, 500, "g"),
                ingrediente(3L, "Ovos", CategoriaIngrediente.PROTEINA, 6, "un")));

        List<IngredienteResponse> respostas = service.listar(CategoriaIngrediente.PROTEINA);

        assertThat(respostas).hasSize(2);
        assertThat(respostas).extracting(IngredienteResponse::nome)
                .containsExactly("Peito de frango", "Ovos");
        assertThat(respostas).allMatch(r -> r.categoria() == CategoriaIngrediente.PROTEINA);
        verify(repository, never()).findAllByUsuarioIdOrderByIdAsc(any());
    }

    @Test
    void listarSemFiltroDeveConsultarTodosDoUsuario() {
        when(repository.findAllByUsuarioIdOrderByIdAsc(1L)).thenReturn(List.of());

        service.listar(null);

        verify(repository, never()).findByUsuarioIdAndCategoriaOrderByIdAsc(any(), any());
    }

    @Test
    void listarDeveRetornarListaVaziaQuandoNaoHaCorrespondencia() {
        when(repository.findByUsuarioIdAndCategoriaOrderByIdAsc(1L, CategoriaIngrediente.VEGETAL)).thenReturn(List.of());

        List<IngredienteResponse> respostas = service.listar(CategoriaIngrediente.VEGETAL);

        assertThat(respostas).isEmpty();
    }

    @Test
    void buscarPorIdDeveRetornarIngrediente() {
        when(repository.findByIdAndUsuarioId(1L, 1L)).thenReturn(Optional.of(
                ingrediente(1L, "Peito de frango", CategoriaIngrediente.PROTEINA, 500, "g")));

        IngredienteResponse resposta = service.buscarPorId(1L);

        assertThat(resposta.id()).isEqualTo(1L);
        assertThat(resposta.nome()).isEqualTo("Peito de frango");
        assertThat(resposta.categoria()).isEqualTo(CategoriaIngrediente.PROTEINA);
        assertThat(resposta.quantidade()).isEqualTo(500);
        assertThat(resposta.unidade()).isEqualTo("g");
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
        IngredienteRequest request = new IngredienteRequest(
                "  Peito de frango  ", CategoriaIngrediente.PROTEINA, 500, "  g  ");
        when(repository.save(any(Ingrediente.class))).thenAnswer(inv -> {
            Ingrediente ingrediente = inv.getArgument(0);
            ingrediente.setId(10L);
            return ingrediente;
        });

        IngredienteResponse resposta = service.criar(request);

        assertThat(resposta.id()).isEqualTo(10L);
        assertThat(resposta.nome()).isEqualTo("Peito de frango");
        assertThat(resposta.categoria()).isEqualTo(CategoriaIngrediente.PROTEINA);
        assertThat(resposta.quantidade()).isEqualTo(500);
        assertThat(resposta.unidade()).isEqualTo("g");
        verify(repository).save(any(Ingrediente.class));
    }

    @Test
    void atualizarDeveAlterarDados() {
        Ingrediente existente = ingrediente(1L, "Peito de frango", CategoriaIngrediente.PROTEINA, 500, "g");
        IngredienteRequest request = new IngredienteRequest(
                "  Frango desfiado ", CategoriaIngrediente.PROTEINA, 300, " kg ");
        when(repository.findByIdAndUsuarioId(1L, 1L)).thenReturn(Optional.of(existente));
        when(repository.save(any(Ingrediente.class))).thenAnswer(inv -> inv.getArgument(0));

        IngredienteResponse resposta = service.atualizar(1L, request);

        assertThat(resposta.id()).isEqualTo(1L);
        assertThat(resposta.nome()).isEqualTo("Frango desfiado");
        assertThat(resposta.quantidade()).isEqualTo(300);
        assertThat(resposta.unidade()).isEqualTo("kg");
        verify(repository).save(existente);
    }

    @Test
    void atualizarDeveLancarExcecaoQuandoNaoExiste() {
        IngredienteRequest request = new IngredienteRequest(
                "Arroz", CategoriaIngrediente.CARBOIDRATO, 100, "g");
        when(repository.findByIdAndUsuarioId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.atualizar(99L, request))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("99");
        verify(repository, never()).save(any());
    }

    @Test
    void deletarDeveRemoverIngrediente() {
        Ingrediente existente = ingrediente(1L, "Peito de frango", CategoriaIngrediente.PROTEINA, 500, "g");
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

    @Test
    void listarEntidadesDeveRetornarIngredientesDoUsuario() {
        when(repository.findAllByUsuarioIdOrderByIdAsc(1L)).thenReturn(List.of(
                ingrediente(1L, "Peito de frango", CategoriaIngrediente.PROTEINA, 500, "g")));

        List<Ingrediente> entidades = service.listarEntidades();

        assertThat(entidades).hasSize(1);
        assertThat(entidades.get(0).getNome()).isEqualTo("Peito de frango");
    }

    private Ingrediente ingrediente(Long id, String nome, CategoriaIngrediente categoria,
                                    int quantidade, String unidade) {
        return Ingrediente.builder()
                .id(id)
                .nome(nome)
                .categoria(categoria)
                .quantidade(quantidade)
                .unidade(unidade)
                .build();
    }
}

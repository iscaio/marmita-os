package br.com.marmitaos.service;

import br.com.marmitaos.domain.CategoriaIngrediente;
import br.com.marmitaos.domain.Ingrediente;
import br.com.marmitaos.domain.Usuario;
import br.com.marmitaos.dto.IngredienteRequest;
import br.com.marmitaos.dto.IngredienteResponse;
import br.com.marmitaos.exception.RecursoNaoEncontradoException;
import br.com.marmitaos.repository.IngredienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class IngredienteService {

    private final IngredienteRepository repository;
    private final UsuarioAutenticadoProvider usuarioAutenticadoProvider;

    @Transactional(readOnly = true)
    public List<IngredienteResponse> listar(CategoriaIngrediente categoria) {
        Long usuarioId = usuarioAutenticadoProvider.obterId();
        List<Ingrediente> ingredientes = categoria == null
                ? repository.findAllByUsuarioIdOrderByIdAsc(usuarioId)
                : repository.findByUsuarioIdAndCategoriaOrderByIdAsc(usuarioId, categoria);
        return ingredientes.stream()
                .map(IngredienteResponse::from)
                .toList();
    }

    /**
     * Leitura interna para orquestração (ex.: {@link IaService}), sem expor o repository.
     * Sempre resolve o usuário autenticado da requisição corrente (evita IDOR por parâmetro).
     */
    @Transactional(readOnly = true)
    public List<Ingrediente> listarEntidades() {
        return repository.findAllByUsuarioIdOrderByIdAsc(usuarioAutenticadoProvider.obterId());
    }

    @Transactional(readOnly = true)
    public IngredienteResponse buscarPorId(Long id) {
        return IngredienteResponse.from(buscarEntidade(id));
    }

    public IngredienteResponse criar(IngredienteRequest request) {
        Usuario usuario = usuarioAutenticadoProvider.obter();
        Ingrediente ingrediente = Ingrediente.builder()
                .nome(request.nome().trim())
                .categoria(request.categoria())
                .quantidade(request.quantidade())
                .unidade(request.unidade().trim())
                .usuario(usuario)
                .build();
        return IngredienteResponse.from(repository.save(ingrediente));
    }

    public IngredienteResponse atualizar(Long id, IngredienteRequest request) {
        Ingrediente ingrediente = buscarEntidade(id);
        ingrediente.setNome(request.nome().trim());
        ingrediente.setCategoria(request.categoria());
        ingrediente.setQuantidade(request.quantidade());
        ingrediente.setUnidade(request.unidade().trim());
        return IngredienteResponse.from(repository.save(ingrediente));
    }

    public void deletar(Long id) {
        Ingrediente ingrediente = buscarEntidade(id);
        repository.delete(ingrediente);
    }

    private Ingrediente buscarEntidade(Long id) {
        Long usuarioId = usuarioAutenticadoProvider.obterId();
        return repository.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Ingrediente não encontrado com id " + id));
    }
}

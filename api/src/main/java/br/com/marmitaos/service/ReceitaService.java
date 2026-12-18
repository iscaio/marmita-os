package br.com.marmitaos.service;

import br.com.marmitaos.domain.Receita;
import br.com.marmitaos.domain.Usuario;
import br.com.marmitaos.dto.ReceitaRequest;
import br.com.marmitaos.dto.ReceitaResponse;
import br.com.marmitaos.exception.RecursoNaoEncontradoException;
import br.com.marmitaos.repository.ReceitaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ReceitaService {

    private final ReceitaRepository repository;
    private final UsuarioAutenticadoProvider usuarioAutenticadoProvider;

    @Transactional(readOnly = true)
    public List<ReceitaResponse> listar() {
        return listarEntidades().stream()
                .map(ReceitaResponse::from)
                .toList();
    }

    /**
     * Leitura interna para orquestração (ex.: {@link IaService}), sem expor o repository.
     * Sempre resolve o usuário autenticado da requisição corrente (evita IDOR por parâmetro).
     */
    @Transactional(readOnly = true)
    public List<Receita> listarEntidades() {
        return repository.findAllByUsuarioIdOrderByIdAsc(usuarioAutenticadoProvider.obterId());
    }

    @Transactional(readOnly = true)
    public ReceitaResponse buscarPorId(Long id) {
        return ReceitaResponse.from(buscarEntidade(id));
    }

    public ReceitaResponse criar(ReceitaRequest request) {
        Usuario usuario = usuarioAutenticadoProvider.obter();
        Receita receita = Receita.builder()
                .nome(request.nome().trim())
                .ingredientes(normalizarIngredientes(request.ingredientes()))
                .kcal(request.kcal())
                .proteina(request.proteina())
                .rendimento(request.rendimento())
                .modoPreparo(request.modoPreparo().trim())
                .usuario(usuario)
                .build();
        return ReceitaResponse.from(repository.save(receita));
    }

    public ReceitaResponse atualizar(Long id, ReceitaRequest request) {
        Receita receita = buscarEntidade(id);
        receita.setNome(request.nome().trim());
        receita.getIngredientes().clear();
        receita.getIngredientes().addAll(normalizarIngredientes(request.ingredientes()));
        receita.setKcal(request.kcal());
        receita.setProteina(request.proteina());
        receita.setRendimento(request.rendimento());
        receita.setModoPreparo(request.modoPreparo().trim());
        return ReceitaResponse.from(repository.save(receita));
    }

    public void deletar(Long id) {
        Receita receita = buscarEntidade(id);
        repository.delete(receita);
    }

    private List<String> normalizarIngredientes(List<String> ingredientes) {
        return ingredientes.stream()
                .map(String::trim)
                .filter(nome -> !nome.isEmpty())
                .toList();
    }

    private Receita buscarEntidade(Long id) {
        Long usuarioId = usuarioAutenticadoProvider.obterId();
        return repository.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Receita não encontrada com id " + id));
    }
}

package br.com.marmitaos.service;

import br.com.marmitaos.domain.Marmita;
import br.com.marmitaos.domain.Usuario;
import br.com.marmitaos.dto.MarmitaRequest;
import br.com.marmitaos.dto.MarmitaResponse;
import br.com.marmitaos.exception.RecursoNaoEncontradoException;
import br.com.marmitaos.exception.RegraNegocioException;
import br.com.marmitaos.repository.MarmitaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class MarmitaService {

    private final MarmitaRepository repository;
    private final UsuarioAutenticadoProvider usuarioAutenticadoProvider;

    @Transactional(readOnly = true)
    public List<MarmitaResponse> listar() {
        Long usuarioId = usuarioAutenticadoProvider.obterId();
        LocalDate hoje = LocalDate.now();
        return repository.findAllByUsuarioIdOrderByIdAsc(usuarioId).stream()
                .map(marmita -> MarmitaResponse.from(marmita, hoje))
                .toList();
    }

    @Transactional(readOnly = true)
    public MarmitaResponse buscarPorId(Long id) {
        return toResponse(buscarEntidade(id));
    }

    public MarmitaResponse criar(MarmitaRequest request) {
        Usuario usuario = usuarioAutenticadoProvider.obter();
        Marmita marmita = Marmita.builder()
                .nome(request.nome().trim())
                .categoria(request.categoria().trim())
                .quantidade(request.quantidade())
                .kcal(request.kcal())
                .proteina(request.proteina())
                .dataPreparo(request.dataPreparo())
                .validadeDias(request.validadeDias())
                .usuario(usuario)
                .build();
        return toResponse(repository.save(marmita));
    }

    public MarmitaResponse atualizar(Long id, MarmitaRequest request) {
        Marmita marmita = buscarEntidade(id);
        aplicarDados(marmita, request);
        return toResponse(repository.save(marmita));
    }

    public void deletar(Long id) {
        Marmita marmita = buscarEntidade(id);
        repository.delete(marmita);
    }

    public MarmitaResponse incrementar(Long id) {
        Marmita marmita = buscarEntidade(id);
        marmita.setQuantidade(marmita.getQuantidade() + 1);
        return toResponse(repository.save(marmita));
    }

    public MarmitaResponse decrementar(Long id) {
        Marmita marmita = buscarEntidade(id);
        if (marmita.getQuantidade() <= 0) {
            throw new RegraNegocioException("Não é possível decrementar: estoque já está zerado");
        }
        marmita.setQuantidade(marmita.getQuantidade() - 1);
        return toResponse(repository.save(marmita));
    }

    private void aplicarDados(Marmita marmita, MarmitaRequest request) {
        marmita.setNome(request.nome().trim());
        marmita.setCategoria(request.categoria().trim());
        marmita.setQuantidade(request.quantidade());
        marmita.setKcal(request.kcal());
        marmita.setProteina(request.proteina());
        marmita.setDataPreparo(request.dataPreparo());
        marmita.setValidadeDias(request.validadeDias());
    }

    private Marmita buscarEntidade(Long id) {
        Long usuarioId = usuarioAutenticadoProvider.obterId();
        return repository.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Marmita não encontrada com id " + id));
    }

    private MarmitaResponse toResponse(Marmita marmita) {
        return MarmitaResponse.from(marmita, LocalDate.now());
    }
}

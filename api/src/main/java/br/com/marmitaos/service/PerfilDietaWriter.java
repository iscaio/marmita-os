package br.com.marmitaos.service;

import br.com.marmitaos.domain.ObjetivoDieta;
import br.com.marmitaos.domain.PerfilDieta;
import br.com.marmitaos.domain.Usuario;
import br.com.marmitaos.dto.PerfilDietaRequest;
import br.com.marmitaos.dto.PerfilDietaResponse;
import br.com.marmitaos.repository.PerfilDietaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writer interno do perfil de dieta em transação própria
 * ({@code REQUIRES_NEW}).
 *
 * <p>
 * Exceção justificada ao §4 de {@code spring-java-rules}: o acesso direto ao
 * {@link PerfilDietaRepository} existe apenas neste bean para que a escrita
 * ocorra em uma nova
 * transação, permitindo (a) o INSERT a partir de um contexto {@code readOnly}
 * (ex.: {@code IaService})
 * e (b) o retry de corrida em caso de violação da constraint única após
 * rollback da transação interna.
 */
@Component
@RequiredArgsConstructor
public class PerfilDietaWriter {

    private final PerfilDietaRepository repository;
    private final UsuarioService usuarioService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PerfilDietaResponse criarPara(Long usuarioId) {
        Usuario usuario = usuarioService.buscarPorId(usuarioId);

        PerfilDieta padrao = PerfilDieta.builder()
                .nome("Meu perfil")
                .objetivo(ObjetivoDieta.MANUTENCAO)
                .caloriasDiarias(2000)
                .proteinasDiarias(150)
                .refeicoesPorDia(4)
                .observacoes("Perfil padrão criado automaticamente. Atualize com seus dados.")
                .usuario(usuario)
                .build();
        return PerfilDietaResponse.from(repository.saveAndFlush(padrao));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PerfilDietaResponse atualizarPara(Long usuarioId, PerfilDietaRequest request) {
        PerfilDieta perfil = repository.findByUsuarioId(usuarioId)
                .orElseGet(() -> PerfilDieta.builder()
                        .usuario(usuarioService.buscarPorId(usuarioId))
                        .build());
        aplicarDados(perfil, request);
        return PerfilDietaResponse.from(repository.saveAndFlush(perfil));
    }

    private void aplicarDados(PerfilDieta perfil, PerfilDietaRequest request) {
        perfil.setNome(request.nome().trim());
        perfil.setObjetivo(request.objetivo());
        perfil.setCaloriasDiarias(request.caloriasDiarias());
        perfil.setProteinasDiarias(request.proteinasDiarias());
        perfil.setRefeicoesPorDia(request.refeicoesPorDia());
        perfil.setObservacoes(request.observacoes() == null ? null : request.observacoes().trim());
    }
}

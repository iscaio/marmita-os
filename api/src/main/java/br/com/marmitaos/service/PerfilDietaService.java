package br.com.marmitaos.service;

import br.com.marmitaos.dto.PerfilDietaRequest;
import br.com.marmitaos.dto.PerfilDietaResponse;
import br.com.marmitaos.repository.PerfilDietaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Perfil de dieta único por usuário: cada usuário possui exatamente um perfil,
 * criado automaticamente com valores padrão na primeira leitura.
 */
@Service
@RequiredArgsConstructor
public class PerfilDietaService {

    private final PerfilDietaRepository repository;
    private final UsuarioAutenticadoProvider usuarioAutenticadoProvider;
    private final PerfilDietaWriter perfilDietaWriter;

    @Transactional(readOnly = true)
    public PerfilDietaResponse obterAtual() {
        Long usuarioId = usuarioAutenticadoProvider.obterId();
        return repository.findByUsuarioId(usuarioId)
                .map(PerfilDietaResponse::from)
                .orElseGet(() -> obterOuCriarPadrao(usuarioId));
    }

    public PerfilDietaResponse atualizarAtual(PerfilDietaRequest request) {
        Long usuarioId = usuarioAutenticadoProvider.obterId();
        try {
            return perfilDietaWriter.atualizarPara(usuarioId, request);
        } catch (DataIntegrityViolationException ex) {
            // Corrida: outro fluxo criou o perfil deste usuário ao mesmo tempo.
            // A primeira tentativa já foi revertida (REQUIRES_NEW); a segunda roda em nova transação.
            return perfilDietaWriter.atualizarPara(usuarioId, request);
        }
    }

    private PerfilDietaResponse obterOuCriarPadrao(Long usuarioId) {
        try {
            return perfilDietaWriter.criarPara(usuarioId);
        } catch (DataIntegrityViolationException ex) {
            // Corrida: outro fluxo criou o perfil padrão deste usuário ao mesmo tempo.
            return repository.findByUsuarioId(usuarioId)
                    .map(PerfilDietaResponse::from)
                    .orElseThrow(() -> ex);
        }
    }
}

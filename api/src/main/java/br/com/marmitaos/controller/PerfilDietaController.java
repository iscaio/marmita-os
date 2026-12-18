package br.com.marmitaos.controller;

import br.com.marmitaos.dto.PerfilDietaRequest;
import br.com.marmitaos.dto.PerfilDietaResponse;
import br.com.marmitaos.service.PerfilDietaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dieta")
@RequiredArgsConstructor
public class PerfilDietaController {

    private final PerfilDietaService service;

    @GetMapping
    public PerfilDietaResponse obterAtual() {
        return service.obterAtual();
    }

    @PutMapping
    public PerfilDietaResponse atualizarAtual(@Valid @RequestBody PerfilDietaRequest request) {
        return service.atualizarAtual(request);
    }
}

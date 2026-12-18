package br.com.marmitaos.controller;

import br.com.marmitaos.dto.SugestaoIaRequest;
import br.com.marmitaos.dto.SugestaoReceitaResponse;
import br.com.marmitaos.service.IaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ia")
@RequiredArgsConstructor
public class IaController {

    private final IaService service;

    @PostMapping("/sugerir")
    public List<SugestaoReceitaResponse> sugerir(@Valid @RequestBody(required = false) SugestaoIaRequest request) {
        return service.sugerir(request);
    }
}

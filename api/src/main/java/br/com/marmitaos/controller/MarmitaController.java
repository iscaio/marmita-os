package br.com.marmitaos.controller;

import br.com.marmitaos.dto.MarmitaRequest;
import br.com.marmitaos.dto.MarmitaResponse;
import br.com.marmitaos.service.MarmitaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/marmitas")
@RequiredArgsConstructor
public class MarmitaController {

    private final MarmitaService service;

    @GetMapping
    public List<MarmitaResponse> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public MarmitaResponse buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<MarmitaResponse> criar(@Valid @RequestBody MarmitaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(request));
    }

    @PutMapping("/{id}")
    public MarmitaResponse atualizar(@PathVariable Long id, @Valid @RequestBody MarmitaRequest request) {
        return service.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        service.deletar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/incrementar")
    public MarmitaResponse incrementar(@PathVariable Long id) {
        return service.incrementar(id);
    }

    @PatchMapping("/{id}/decrementar")
    public MarmitaResponse decrementar(@PathVariable Long id) {
        return service.decrementar(id);
    }
}

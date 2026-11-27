package com.pedrolemos.estoque.controller;

import com.pedrolemos.estoque.dto.empresa.EmpresaRequest;
import com.pedrolemos.estoque.dto.empresa.EmpresaResponse;
import com.pedrolemos.estoque.dto.empresa.EmpresaUpdateRequest;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorResponse;
import com.pedrolemos.estoque.service.EmpresaService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/empresas")
public class EmpresaController {

    private final EmpresaService empresaService;

    public EmpresaController(EmpresaService empresaService) {
        this.empresaService = empresaService;
    }

    @GetMapping
    public ResponseEntity<List<EmpresaResponse>> listar() {
        return ResponseEntity.ok(empresaService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmpresaResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(empresaService.buscarPorId(id));
    }

    @GetMapping("/{id}/fornecedores")
    public ResponseEntity<List<FornecedorResponse>> listarFornecedores(@PathVariable Long id) {
        return ResponseEntity.ok(empresaService.listarFornecedores(id));
    }

    @PostMapping
    public ResponseEntity<EmpresaResponse> criar(@Valid @RequestBody EmpresaRequest request) {
        EmpresaResponse criada = empresaService.criar(request);
        return ResponseEntity.created(uriDoRecurso(criada.id())).body(criada);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EmpresaResponse> atualizar(@PathVariable Long id,
                                                     @Valid @RequestBody EmpresaUpdateRequest request) {
        return ResponseEntity.ok(empresaService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        empresaService.deletar(id);
        return ResponseEntity.noContent().build();
    }

    private static URI uriDoRecurso(Long id) {
        return ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
    }
}

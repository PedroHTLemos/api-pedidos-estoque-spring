package com.pedrolemos.estoque.controller;

import com.pedrolemos.estoque.dto.PageResponse;
import com.pedrolemos.estoque.dto.empresa.EmpresaRequest;
import com.pedrolemos.estoque.dto.empresa.EmpresaResponse;
import com.pedrolemos.estoque.dto.empresa.EmpresaUpdateRequest;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorResponse;
import com.pedrolemos.estoque.service.EmpresaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Tag(name = "Empresas", description = "Cadastro de empresas e vínculo com fornecedores")
@RestController
@RequestMapping("/empresas")
public class EmpresaController {

    private final EmpresaService empresaService;

    public EmpresaController(EmpresaService empresaService) {
        this.empresaService = empresaService;
    }

    @Operation(summary = "Lista empresas com filtros opcionais e paginação")
    @GetMapping
    public ResponseEntity<PageResponse<EmpresaResponse>> listar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String cnpj,
            @PageableDefault(size = 20, sort = "nomeFantasia") Pageable pageable) {
        return ResponseEntity.ok(empresaService.listar(nome, cnpj, pageable));
    }

    @Operation(summary = "Busca uma empresa pelo ID")
    @GetMapping("/{id}")
    public ResponseEntity<EmpresaResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(empresaService.buscarPorId(id));
    }

    @Operation(summary = "Lista os fornecedores vinculados a uma empresa")
    @GetMapping("/{id}/fornecedores")
    public ResponseEntity<List<FornecedorResponse>> listarFornecedores(@PathVariable Long id) {
        return ResponseEntity.ok(empresaService.listarFornecedores(id));
    }

    @Operation(summary = "Cadastra uma empresa com seus fornecedores")
    @PostMapping
    public ResponseEntity<EmpresaResponse> criar(@Valid @RequestBody EmpresaRequest request) {
        EmpresaResponse criada = empresaService.criar(request);
        return ResponseEntity.created(uriDoRecurso(criada.id())).body(criada);
    }

    @Operation(summary = "Atualiza nome, CEP e vínculos de uma empresa (CNPJ não é editável)")
    @PutMapping("/{id}")
    public ResponseEntity<EmpresaResponse> atualizar(@PathVariable Long id,
                                                     @Valid @RequestBody EmpresaUpdateRequest request) {
        return ResponseEntity.ok(empresaService.atualizar(id, request));
    }

    @Operation(summary = "Remove uma empresa e seus vínculos")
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

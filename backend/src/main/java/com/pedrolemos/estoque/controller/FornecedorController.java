package com.pedrolemos.estoque.controller;

import com.pedrolemos.estoque.dto.PageResponse;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorRequest;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorResponse;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorUpdateRequest;
import com.pedrolemos.estoque.service.FornecedorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Tag(name = "Fornecedores", description = "Cadastro e consulta de fornecedores (pessoas físicas e jurídicas)")
@RestController
@RequestMapping("/fornecedores")
public class FornecedorController {

    private final FornecedorService fornecedorService;

    public FornecedorController(FornecedorService fornecedorService) {
        this.fornecedorService = fornecedorService;
    }

    @Operation(summary = "Lista fornecedores com filtros opcionais e paginação")
    @GetMapping
    public ResponseEntity<PageResponse<FornecedorResponse>> listar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String cpfCnpj,
            @PageableDefault(size = 20, sort = "nome") Pageable pageable) {
        return ResponseEntity.ok(fornecedorService.listar(nome, cpfCnpj, pageable));
    }

    @Operation(summary = "Busca um fornecedor pelo ID")
    @GetMapping("/{id}")
    public ResponseEntity<FornecedorResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(fornecedorService.buscarPorId(id));
    }

    @Operation(summary = "Cadastra um fornecedor")
    @PostMapping
    public ResponseEntity<FornecedorResponse> criar(@Valid @RequestBody FornecedorRequest request) {
        FornecedorResponse criado = fornecedorService.criar(request);
        return ResponseEntity.created(uriDoRecurso(criado.id())).body(criado);
    }

    @Operation(summary = "Atualiza os dados de um fornecedor (CPF/CNPJ não é editável)")
    @PutMapping("/{id}")
    public ResponseEntity<FornecedorResponse> atualizar(@PathVariable Long id,
                                                        @Valid @RequestBody FornecedorUpdateRequest request) {
        return ResponseEntity.ok(fornecedorService.atualizar(id, request));
    }

    @Operation(summary = "Remove um fornecedor e seus vínculos com empresas")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        fornecedorService.deletar(id);
        return ResponseEntity.noContent().build();
    }

    private static URI uriDoRecurso(Long id) {
        return ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
    }
}

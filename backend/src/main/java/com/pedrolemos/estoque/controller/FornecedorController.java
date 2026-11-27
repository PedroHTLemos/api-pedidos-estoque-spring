package com.pedrolemos.estoque.controller;

import com.pedrolemos.estoque.dto.fornecedor.FornecedorRequest;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorResponse;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorUpdateRequest;
import com.pedrolemos.estoque.service.FornecedorService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/fornecedores")
public class FornecedorController {

    private final FornecedorService fornecedorService;

    public FornecedorController(FornecedorService fornecedorService) {
        this.fornecedorService = fornecedorService;
    }

    @GetMapping
    public ResponseEntity<List<FornecedorResponse>> listar() {
        return ResponseEntity.ok(fornecedorService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<FornecedorResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(fornecedorService.buscarPorId(id));
    }

    @GetMapping("/buscar/nome")
    public ResponseEntity<List<FornecedorResponse>> buscarPorNome(@RequestParam String nome) {
        return ResponseEntity.ok(fornecedorService.buscarPorNome(nome));
    }

    @GetMapping("/buscar/cpfcnpj")
    public ResponseEntity<List<FornecedorResponse>> buscarPorCpfCnpj(@RequestParam String cpfCnpj) {
        return ResponseEntity.ok(fornecedorService.buscarPorCpfCnpj(cpfCnpj));
    }

    @GetMapping("/buscar")
    public ResponseEntity<List<FornecedorResponse>> buscarPorNomeECpfCnpj(@RequestParam String nome,
                                                                          @RequestParam String cpfCnpj) {
        return ResponseEntity.ok(fornecedorService.buscarPorNomeECpfCnpj(nome, cpfCnpj));
    }

    @PostMapping
    public ResponseEntity<FornecedorResponse> criar(@Valid @RequestBody FornecedorRequest request) {
        FornecedorResponse criado = fornecedorService.criar(request);
        return ResponseEntity.created(uriDoRecurso(criado.id())).body(criado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<FornecedorResponse> atualizar(@PathVariable Long id,
                                                        @Valid @RequestBody FornecedorUpdateRequest request) {
        return ResponseEntity.ok(fornecedorService.atualizar(id, request));
    }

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

package com.pedrolemos.estoque.controller;

import com.pedrolemos.estoque.dto.PageResponse;
import com.pedrolemos.estoque.dto.estoque.EntradaEstoqueRequest;
import com.pedrolemos.estoque.dto.estoque.MovimentacaoResponse;
import com.pedrolemos.estoque.dto.produto.ProdutoRequest;
import com.pedrolemos.estoque.dto.produto.ProdutoResponse;
import com.pedrolemos.estoque.dto.produto.ProdutoUpdateRequest;
import com.pedrolemos.estoque.security.UsuarioAtual;
import com.pedrolemos.estoque.service.ProdutoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Tag(name = "Produtos", description = "Produtos por fornecedor, entradas de estoque e movimentações")
@RestController
@RequestMapping("/produtos")
public class ProdutoController {

    private final ProdutoService produtoService;
    private final UsuarioAtual usuarioAtual;

    public ProdutoController(ProdutoService produtoService, UsuarioAtual usuarioAtual) {
        this.produtoService = produtoService;
        this.usuarioAtual = usuarioAtual;
    }

    @Operation(summary = "Lista produtos com filtros opcionais e paginação")
    @GetMapping
    public ResponseEntity<PageResponse<ProdutoResponse>> listar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String sku,
            @RequestParam(required = false) Long fornecedorId,
            @RequestParam(required = false) Boolean ativo,
            @PageableDefault(size = 20, sort = "nome") Pageable pageable) {
        return ResponseEntity.ok(produtoService.listar(nome, sku, fornecedorId, ativo, pageable));
    }

    @Operation(summary = "Busca um produto pelo ID")
    @GetMapping("/{id}")
    public ResponseEntity<ProdutoResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(produtoService.buscarPorId(id));
    }

    @Operation(summary = "Cadastra um produto (estoque inicial sempre zero)")
    @PostMapping
    public ResponseEntity<ProdutoResponse> criar(@Valid @RequestBody ProdutoRequest request) {
        ProdutoResponse criado = produtoService.criar(request);
        return ResponseEntity.created(uriDoRecurso(criado.id())).body(criado);
    }

    @Operation(summary = "Atualiza nome, preço e situação do produto (SKU, fornecedor e estoque não são editáveis)")
    @PutMapping("/{id}")
    public ResponseEntity<ProdutoResponse> atualizar(@PathVariable Long id,
                                                     @Valid @RequestBody ProdutoUpdateRequest request) {
        return ResponseEntity.ok(produtoService.atualizar(id, request));
    }

    @Operation(summary = "Desativa um produto (não é removido, para preservar o histórico)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desativar(@PathVariable Long id) {
        produtoService.desativar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Registra entrada de estoque")
    @PostMapping("/{id}/entradas")
    public ResponseEntity<MovimentacaoResponse> registrarEntrada(@PathVariable Long id,
                                                                 @Valid @RequestBody EntradaEstoqueRequest request) {
        MovimentacaoResponse movimentacao = produtoService.registrarEntrada(id, request, usuarioAtual.email());
        return ResponseEntity.status(HttpStatus.CREATED).body(movimentacao);
    }

    @Operation(summary = "Lista as movimentações de estoque do produto, da mais recente para a mais antiga")
    @GetMapping("/{id}/movimentacoes")
    public ResponseEntity<PageResponse<MovimentacaoResponse>> listarMovimentacoes(
            @PathVariable Long id,
            @PageableDefault(size = 20, sort = {"criadoEm", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(produtoService.listarMovimentacoes(id, pageable));
    }

    private static URI uriDoRecurso(Long id) {
        return ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
    }
}

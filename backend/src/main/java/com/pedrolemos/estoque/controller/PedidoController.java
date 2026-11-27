package com.pedrolemos.estoque.controller;

import com.pedrolemos.estoque.dto.PageResponse;
import com.pedrolemos.estoque.dto.pedido.PedidoRequest;
import com.pedrolemos.estoque.dto.pedido.PedidoResponse;
import com.pedrolemos.estoque.model.StatusPedido;
import com.pedrolemos.estoque.security.UsuarioAtual;
import com.pedrolemos.estoque.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Tag(name = "Pedidos", description = "Pedidos de empresas, com baixa atômica no estoque e cancelamento")
@RestController
@RequestMapping("/pedidos")
public class PedidoController {

    private final PedidoService pedidoService;
    private final UsuarioAtual usuarioAtual;

    public PedidoController(PedidoService pedidoService, UsuarioAtual usuarioAtual) {
        this.pedidoService = pedidoService;
        this.usuarioAtual = usuarioAtual;
    }

    @Operation(summary = "Cria um pedido, dá baixa no estoque de todos os itens (tudo ou nada)")
    @PostMapping
    public ResponseEntity<PedidoResponse> criar(@Valid @RequestBody PedidoRequest request) {
        PedidoResponse criado = pedidoService.criar(request, usuarioAtual.email());
        return ResponseEntity.created(uriDoRecurso(criado.id())).body(criado);
    }

    @Operation(summary = "Lista pedidos com filtros opcionais de empresa e status, paginados")
    @GetMapping
    public ResponseEntity<PageResponse<PedidoResponse>> listar(
            @RequestParam(required = false) Long empresaId,
            @RequestParam(required = false) StatusPedido status,
            @PageableDefault(size = 20, sort = {"criadoEm", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(pedidoService.listar(empresaId, status, pageable));
    }

    @Operation(summary = "Busca um pedido pelo ID, com os itens")
    @GetMapping("/{id}")
    public ResponseEntity<PedidoResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.buscarPorId(id));
    }

    @Operation(summary = "Cancela o pedido e devolve as quantidades ao estoque")
    @PostMapping("/{id}/cancelamento")
    public ResponseEntity<PedidoResponse> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.cancelar(id, usuarioAtual.email()));
    }

    private static URI uriDoRecurso(Long id) {
        return ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
    }
}

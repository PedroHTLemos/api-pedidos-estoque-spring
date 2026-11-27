package com.pedrolemos.estoque.controller;

import com.pedrolemos.estoque.dto.painel.PainelResponse;
import com.pedrolemos.estoque.service.PainelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Painel", description = "Indicadores resumidos para a tela inicial")
@RestController
@RequestMapping("/painel")
public class PainelController {

    private final PainelService painelService;

    public PainelController(PainelService painelService) {
        this.painelService = painelService;
    }

    @Operation(summary = "Retorna os indicadores do painel: cadastros, estoque crítico e pedidos")
    @GetMapping
    public ResponseEntity<PainelResponse> obter() {
        return ResponseEntity.ok(painelService.obter());
    }
}

package com.pedrolemos.estoque.service;

import com.pedrolemos.estoque.dto.painel.PainelResponse;
import com.pedrolemos.estoque.dto.painel.PainelResponse.FornecedoresResumo;
import com.pedrolemos.estoque.dto.painel.PainelResponse.PedidoRecente;
import com.pedrolemos.estoque.dto.painel.PainelResponse.PedidosNoMes;
import com.pedrolemos.estoque.dto.painel.PainelResponse.ProdutoEstoqueCritico;
import com.pedrolemos.estoque.dto.painel.PainelResponse.ProdutosResumo;
import com.pedrolemos.estoque.model.Produto;
import com.pedrolemos.estoque.model.StatusPedido;
import com.pedrolemos.estoque.repository.EmpresaRepository;
import com.pedrolemos.estoque.repository.FornecedorRepository;
import com.pedrolemos.estoque.repository.PedidoRecenteView;
import com.pedrolemos.estoque.repository.PedidoRepository;
import com.pedrolemos.estoque.repository.ProdutoRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PainelService {

    static final int LIMITE_ESTOQUE_CRITICO = 5;
    static final int LIMITE_PEDIDOS_RECENTES = 5;

    private final EmpresaRepository empresaRepository;
    private final FornecedorRepository fornecedorRepository;
    private final ProdutoRepository produtoRepository;
    private final PedidoRepository pedidoRepository;
    private final Clock clock;

    public PainelService(EmpresaRepository empresaRepository,
                         FornecedorRepository fornecedorRepository,
                         ProdutoRepository produtoRepository,
                         PedidoRepository pedidoRepository,
                         Clock clock) {
        this.empresaRepository = empresaRepository;
        this.fornecedorRepository = fornecedorRepository;
        this.produtoRepository = produtoRepository;
        this.pedidoRepository = pedidoRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PainelResponse obter() {
        LocalDateTime inicioMes = LocalDate.now(clock).withDayOfMonth(1).atStartOfDay();
        LocalDateTime inicioProximoMes = inicioMes.plusMonths(1);

        long pedidosNoMes = pedidoRepository.countByStatusAndCriadoEmGreaterThanEqualAndCriadoEmLessThan(
                StatusPedido.CONFIRMADO, inicioMes, inicioProximoMes);
        BigDecimal faturado = pedidoRepository.somarTotalPorStatusNoPeriodo(
                StatusPedido.CONFIRMADO, inicioMes, inicioProximoMes);
        BigDecimal faturadoNoMes = faturado != null ? faturado : BigDecimal.ZERO;

        return new PainelResponse(
                empresaRepository.count(),
                new FornecedoresResumo(fornecedorRepository.count(), fornecedorRepository.contarPessoasFisicas()),
                new ProdutosResumo(
                        produtoRepository.countByAtivoTrue(),
                        produtoRepository.countByAtivoTrueAndEstoque(0)),
                new PedidosNoMes(pedidosNoMes, faturadoNoMes),
                estoqueCritico(),
                pedidosRecentes());
    }

    private List<ProdutoEstoqueCritico> estoqueCritico() {
        return produtoRepository
                .findByAtivoTrueAndEstoqueLessThanEqualOrderByEstoqueAscNomeAsc(
                        LIMITE_ESTOQUE_CRITICO, PageRequest.of(0, LIMITE_ESTOQUE_CRITICO))
                .stream()
                .map(PainelService::paraEstoqueCritico)
                .toList();
    }

    private List<PedidoRecente> pedidosRecentes() {
        return pedidoRepository.findRecentes(PageRequest.of(0, LIMITE_PEDIDOS_RECENTES)).stream()
                .map(PainelService::paraPedidoRecente)
                .toList();
    }

    private static ProdutoEstoqueCritico paraEstoqueCritico(Produto produto) {
        return new ProdutoEstoqueCritico(
                produto.getId(),
                produto.getSku(),
                produto.getNome(),
                produto.getFornecedor().getNome(),
                produto.getEstoque());
    }

    private static PedidoRecente paraPedidoRecente(PedidoRecenteView pedido) {
        return new PedidoRecente(
                pedido.getId(),
                pedido.getEmpresa(),
                pedido.getQuantidadeItens().intValue(),
                pedido.getTotal(),
                pedido.getStatus(),
                pedido.getCriadoEm());
    }
}

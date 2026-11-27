package com.pedrolemos.estoque.service;

import com.pedrolemos.estoque.dto.PageResponse;
import com.pedrolemos.estoque.dto.pedido.ItemPedidoRequest;
import com.pedrolemos.estoque.dto.pedido.PedidoRequest;
import com.pedrolemos.estoque.dto.pedido.PedidoResponse;
import com.pedrolemos.estoque.exception.ConflitoException;
import com.pedrolemos.estoque.exception.RecursoNaoEncontradoException;
import com.pedrolemos.estoque.exception.RegraNegocioException;
import com.pedrolemos.estoque.exception.RequisicaoInvalidaException;
import com.pedrolemos.estoque.mapper.PedidoMapper;
import com.pedrolemos.estoque.mapper.ProdutoMapper;
import com.pedrolemos.estoque.model.Empresa;
import com.pedrolemos.estoque.model.Fornecedor;
import com.pedrolemos.estoque.model.ItemPedido;
import com.pedrolemos.estoque.model.Pedido;
import com.pedrolemos.estoque.model.Produto;
import com.pedrolemos.estoque.model.StatusPedido;
import com.pedrolemos.estoque.repository.EmpresaRepository;
import com.pedrolemos.estoque.repository.PedidoRepository;
import com.pedrolemos.estoque.repository.PedidoSpecifications;
import com.pedrolemos.estoque.repository.ProdutoRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidoService {

    private final EmpresaRepository empresaRepository;
    private final ProdutoRepository produtoRepository;
    private final PedidoRepository pedidoRepository;
    private final EstoqueService estoqueService;
    private final EntityManager entityManager;
    private final Clock clock;

    public PedidoService(EmpresaRepository empresaRepository,
                         ProdutoRepository produtoRepository,
                         PedidoRepository pedidoRepository,
                         EstoqueService estoqueService,
                         EntityManager entityManager,
                         Clock clock) {
        this.empresaRepository = empresaRepository;
        this.produtoRepository = produtoRepository;
        this.pedidoRepository = pedidoRepository;
        this.estoqueService = estoqueService;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    @Transactional
    public PedidoResponse criar(PedidoRequest request, String usuario) {
        Empresa empresa = empresaRepository.findById(request.empresaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Empresa não encontrada: " + request.empresaId()));

        List<ItemPedidoRequest> itens = request.itens().stream()
                .sorted(Comparator.comparing(ItemPedidoRequest::produtoId))
                .toList();
        Set<Long> produtoIds = itens.stream().map(ItemPedidoRequest::produtoId).collect(Collectors.toSet());
        if (produtoIds.size() != itens.size()) {
            throw new RequisicaoInvalidaException("Há produtos repetidos no pedido.");
        }

        Map<Long, Produto> produtos = produtoRepository.findAllById(produtoIds).stream()
                .collect(Collectors.toMap(Produto::getId, Function.identity()));
        for (Long id : produtoIds) {
            if (!produtos.containsKey(id)) {
                throw new RecursoNaoEncontradoException("Produto não encontrado: " + id);
            }
        }

        Set<Long> fornecedoresDaEmpresa = empresa.getFornecedores().stream()
                .map(Fornecedor::getId)
                .collect(Collectors.toSet());
        for (ItemPedidoRequest item : itens) {
            Produto produto = produtos.get(item.produtoId());
            if (!produto.isAtivo()) {
                throw new RegraNegocioException("Produto inativo: SKU " + produto.getSku() + ".");
            }
            if (!fornecedoresDaEmpresa.contains(produto.getFornecedor().getId())) {
                throw new RegraNegocioException("Produto SKU " + produto.getSku()
                        + " não pertence a fornecedor vinculado à empresa.");
            }
        }

        List<Integer> saldosApos = new ArrayList<>(itens.size());
        for (ItemPedidoRequest item : itens) {
            saldosApos.add(estoqueService.baixar(produtos.get(item.produtoId()), item.quantidade()));
        }

        Pedido pedido = new Pedido(empresa, StatusPedido.CONFIRMADO, usuario, LocalDateTime.now(clock));
        BigDecimal total = BigDecimal.ZERO;
        for (ItemPedidoRequest item : itens) {
            Produto produto = produtos.get(item.produtoId());
            BigDecimal precoUnitario = produto.getPreco();
            BigDecimal subtotal = ProdutoMapper.dinheiro(precoUnitario.multiply(BigDecimal.valueOf(item.quantidade())));
            pedido.adicionarItem(new ItemPedido(produto, item.quantidade(), precoUnitario, subtotal));
            total = total.add(subtotal);
        }
        pedido.setTotal(ProdutoMapper.dinheiro(total));
        pedidoRepository.save(pedido);

        for (int i = 0; i < itens.size(); i++) {
            ItemPedidoRequest item = itens.get(i);
            estoqueService.registrarSaidaPedido(
                    produtos.get(item.produtoId()), item.quantidade(), saldosApos.get(i), pedido, usuario);
        }
        return PedidoMapper.toResponse(pedido);
    }

    @Transactional(readOnly = true)
    public PageResponse<PedidoResponse> listar(Long empresaId, StatusPedido status, Pageable pageable) {
        return PageResponse.de(
                pedidoRepository.findAll(PedidoSpecifications.filtrar(empresaId, status), pageable),
                PedidoMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public PedidoResponse buscarPorId(Long id) {
        return PedidoMapper.toResponse(buscarEntidade(id));
    }

    @Transactional
    public PedidoResponse cancelar(Long id, String usuario) {
        int linhas = pedidoRepository.transicionarStatus(
                id, StatusPedido.CONFIRMADO, StatusPedido.CANCELADO, LocalDateTime.now(clock));
        if (linhas == 0) {
            if (!pedidoRepository.existsById(id)) {
                throw new RecursoNaoEncontradoException("Pedido não encontrado: " + id);
            }
            throw new ConflitoException("Pedido já está cancelado.");
        }

        Pedido pedido = buscarEntidade(id);
        entityManager.refresh(pedido);
        List<ItemPedido> itens = pedido.getItens().stream()
                .sorted(Comparator.comparing((ItemPedido i) -> i.getProduto().getId()))
                .toList();
        for (ItemPedido item : itens) {
            estoqueService.estornar(item.getProduto(), item.getQuantidade(), pedido, usuario);
        }
        return PedidoMapper.toResponse(pedido);
    }

    private Pedido buscarEntidade(Long id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado: " + id));
    }
}

package com.pedrolemos.estoque.service;

import com.pedrolemos.estoque.exception.RegraNegocioException;
import com.pedrolemos.estoque.model.MovimentacaoEstoque;
import com.pedrolemos.estoque.model.Pedido;
import com.pedrolemos.estoque.model.Produto;
import com.pedrolemos.estoque.model.TipoMovimentacao;
import com.pedrolemos.estoque.repository.MovimentacaoEstoqueRepository;
import com.pedrolemos.estoque.repository.ProdutoRepository;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EstoqueService {

    private final ProdutoRepository produtoRepository;
    private final MovimentacaoEstoqueRepository movimentacaoRepository;
    private final EntityManager entityManager;
    private final Clock clock;

    public EstoqueService(ProdutoRepository produtoRepository,
                          MovimentacaoEstoqueRepository movimentacaoRepository,
                          EntityManager entityManager,
                          Clock clock) {
        this.produtoRepository = produtoRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    @Transactional
    public int baixar(Produto produto, int quantidade) {
        if (!produto.isAtivo()) {
            throw new RegraNegocioException("Produto inativo: SKU " + produto.getSku() + ".");
        }
        int linhas = produtoRepository.baixarEstoque(produto.getId(), quantidade);
        entityManager.refresh(produto);
        if (linhas == 0) {
            throw new RegraNegocioException(String.format(
                    "Estoque insuficiente para o produto SKU %s (disponível %d, solicitado %d).",
                    produto.getSku(), produto.getEstoque(), quantidade));
        }
        return produto.getEstoque();
    }

    @Transactional
    public MovimentacaoEstoque registrarSaidaPedido(Produto produto, int quantidade, int saldoApos,
                                                    Pedido pedido, String usuario) {
        return registrar(produto, TipoMovimentacao.SAIDA_PEDIDO, quantidade, saldoApos, pedido, null, usuario);
    }

    @Transactional
    public MovimentacaoEstoque entrar(Produto produto, int quantidade, String observacao, String usuario) {
        produtoRepository.adicionarEstoque(produto.getId(), quantidade);
        entityManager.refresh(produto);
        return registrar(produto, TipoMovimentacao.ENTRADA, quantidade, produto.getEstoque(),
                null, observacao, usuario);
    }

    @Transactional
    public MovimentacaoEstoque estornar(Produto produto, int quantidade, Pedido pedido, String usuario) {
        produtoRepository.adicionarEstoque(produto.getId(), quantidade);
        entityManager.refresh(produto);
        return registrar(produto, TipoMovimentacao.ESTORNO_CANCELAMENTO, quantidade, produto.getEstoque(),
                pedido, null, usuario);
    }

    private MovimentacaoEstoque registrar(Produto produto, TipoMovimentacao tipo, int quantidade, int saldoApos,
                                          Pedido pedido, String observacao, String usuario) {
        return movimentacaoRepository.save(new MovimentacaoEstoque(
                produto, tipo, quantidade, saldoApos, pedido, observacao, usuario,
                LocalDateTime.now(clock)));
    }
}

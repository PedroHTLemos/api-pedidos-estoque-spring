package com.pedrolemos.estoque.service;

import static com.pedrolemos.estoque.support.DocumentosTestData.cpf;
import static com.pedrolemos.estoque.support.DominioTestData.sku;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pedrolemos.estoque.dto.fornecedor.FornecedorRequest;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorResponse;
import com.pedrolemos.estoque.dto.produto.ProdutoRequest;
import com.pedrolemos.estoque.dto.produto.ProdutoResponse;
import com.pedrolemos.estoque.model.Produto;
import com.pedrolemos.estoque.repository.ProdutoRepository;
import com.pedrolemos.estoque.support.IntegrationTest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class EstoqueAtomicoBancoTest {

    @Autowired
    private FornecedorService fornecedorService;

    @Autowired
    private ProdutoService produtoService;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void checkDoBancoDeveImpedirEstoqueNegativoMesmoComSqlDireto() {
        long produtoId = criarProduto();

        assertThatThrownBy(() -> entityManager.createNativeQuery(
                        "update produto set estoque = -1 where id = :id")
                .setParameter("id", produtoId)
                .executeUpdate())
                .isInstanceOf(PersistenceException.class)
                .hasStackTraceContaining("ck_produto_estoque");
    }

    @Test
    void estoqueNaoDeveSerSobrescritoPorEntidadeDesatualizadaAoAlterarOutroCampo() {
        long produtoId = criarProduto();

        Produto produto = produtoRepository.findById(produtoId).orElseThrow();
        produtoRepository.adicionarEstoque(produtoId, 5);
        produto.setNome("Nome Alterado");
        produtoRepository.saveAndFlush(produto);

        Object[] linha = (Object[]) entityManager.createNativeQuery(
                        "select estoque, nome from produto where id = :id")
                .setParameter("id", produtoId)
                .getSingleResult();
        assertThat(((Number) linha[0]).intValue()).isEqualTo(5);
        assertThat(linha[1]).isEqualTo("Nome Alterado");
    }

    private long criarProduto() {
        FornecedorResponse fornecedor = fornecedorService.criar(new FornecedorRequest(
                "Fornecedor Banco", cpf(), "MG-1", LocalDate.of(1990, 5, 10),
                "contato@exemplo.com", "30130100"));
        ProdutoResponse produto = produtoService.criar(new ProdutoRequest(
                sku(), "Produto Banco", new BigDecimal("3.00"), fornecedor.id()));
        return produto.id();
    }
}

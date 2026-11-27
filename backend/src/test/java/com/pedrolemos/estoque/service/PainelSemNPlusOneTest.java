package com.pedrolemos.estoque.service;

import static com.pedrolemos.estoque.support.DocumentosTestData.cnpj;
import static org.assertj.core.api.Assertions.assertThat;

import com.pedrolemos.estoque.dto.painel.PainelResponse;
import com.pedrolemos.estoque.model.Empresa;
import com.pedrolemos.estoque.model.Fornecedor;
import com.pedrolemos.estoque.model.ItemPedido;
import com.pedrolemos.estoque.model.Pedido;
import com.pedrolemos.estoque.model.Produto;
import com.pedrolemos.estoque.model.StatusPedido;
import com.pedrolemos.estoque.repository.EmpresaRepository;
import com.pedrolemos.estoque.repository.FornecedorRepository;
import com.pedrolemos.estoque.repository.PedidoRepository;
import com.pedrolemos.estoque.repository.ProdutoRepository;
import com.pedrolemos.estoque.support.IntegrationTest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
@TestPropertySource(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class PainelSemNPlusOneTest {

    private static final int LIMITE_DE_QUERIES = 9;

    @Autowired
    private PainelService painelService;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private FornecedorRepository fornecedorRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private Produto produto;

    @Test
    void consultasDoPainelNaoCrescemComONumeroDePedidos() {
        Empresa empresa = criarEmpresaComProduto();
        criarPedidos(empresa, produto, 1);

        long consultasComUm = consultasDoPainel();

        criarPedidos(empresa, produto, 8);

        long consultasComNove = consultasDoPainel();
        PainelResponse painel = painelService.obter();

        assertThat(consultasComUm).isPositive();
        assertThat(consultasComNove).isEqualTo(consultasComUm);
        assertThat(consultasComNove).isLessThanOrEqualTo(LIMITE_DE_QUERIES);
        assertThat(painel.pedidosRecentes()).hasSize(5);
        assertThat(painel.pedidosRecentes()).allSatisfy(p -> assertThat(p.quantidadeItens()).isEqualTo(1));
    }

    private long consultasDoPainel() {
        entityManager.flush();
        entityManager.clear();
        Statistics stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        stats.clear();
        painelService.obter();
        entityManager.clear();
        return stats.getPrepareStatementCount();
    }

    private void criarPedidos(Empresa empresa, Produto produto, int quantidade) {
        for (int i = 0; i < quantidade; i++) {
            Pedido pedido = new Pedido(empresa, StatusPedido.CONFIRMADO, "teste", LocalDateTime.now());
            pedido.adicionarItem(new ItemPedido(produto, 1, produto.getPreco(), produto.getPreco()));
            pedido.setTotal(produto.getPreco());
            pedidoRepository.save(pedido);
        }
        entityManager.flush();
    }

    private Empresa criarEmpresaComProduto() {
        Fornecedor fornecedor = new Fornecedor();
        fornecedor.setNome("Fornecedor N+1 do Painel");
        fornecedor.setCpfCnpj(cnpj());
        fornecedor.setEmail("n1@exemplo.com");
        fornecedor.setCep("30130100");
        fornecedorRepository.save(fornecedor);

        Produto produto = new Produto();
        produto.setSku("SKU-N1-" + System.nanoTime());
        produto.setNome("Produto N+1");
        produto.setPreco(new BigDecimal("12.50"));
        produto.setFornecedor(fornecedor);
        produto.setCriadoEm(LocalDateTime.now());
        this.produto = produtoRepository.save(produto);

        Empresa empresa = new Empresa();
        empresa.setCnpj(cnpj());
        empresa.setNomeFantasia("Empresa N+1 do Painel");
        empresa.setCep("30130100");
        empresa.setUf("MG");
        Set<Fornecedor> fornecedores = new HashSet<>();
        fornecedores.add(fornecedor);
        empresa.setFornecedores(fornecedores);
        return empresaRepository.save(empresa);
    }
}

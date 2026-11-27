package com.pedrolemos.estoque.service;

import static com.pedrolemos.estoque.support.DocumentosTestData.cnpj;
import static com.pedrolemos.estoque.support.DocumentosTestData.cpf;
import static com.pedrolemos.estoque.support.DominioTestData.sku;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pedrolemos.estoque.dto.PageResponse;
import com.pedrolemos.estoque.dto.empresa.EmpresaRequest;
import com.pedrolemos.estoque.dto.estoque.EntradaEstoqueRequest;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorRequest;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorResponse;
import com.pedrolemos.estoque.dto.pedido.ItemPedidoRequest;
import com.pedrolemos.estoque.dto.pedido.PedidoRequest;
import com.pedrolemos.estoque.dto.pedido.PedidoResponse;
import com.pedrolemos.estoque.dto.produto.ProdutoRequest;
import com.pedrolemos.estoque.dto.produto.ProdutoResponse;
import com.pedrolemos.estoque.dto.empresa.EmpresaResponse;
import com.pedrolemos.estoque.exception.RegraNegocioException;
import com.pedrolemos.estoque.model.StatusPedido;
import com.pedrolemos.estoque.model.TipoMovimentacao;
import com.pedrolemos.estoque.dto.estoque.MovimentacaoResponse;
import com.pedrolemos.estoque.repository.FornecedorRepository;
import com.pedrolemos.estoque.repository.EmpresaRepository;
import com.pedrolemos.estoque.repository.MovimentacaoEstoqueRepository;
import com.pedrolemos.estoque.repository.PedidoRepository;
import com.pedrolemos.estoque.repository.PedidoSpecifications;
import com.pedrolemos.estoque.repository.ProdutoRepository;
import com.pedrolemos.estoque.support.IntegrationTest;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class PedidoTudoOuNadaTest {

    @Autowired
    private FornecedorService fornecedorService;

    @Autowired
    private EmpresaService empresaService;

    @Autowired
    private ProdutoService produtoService;

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private MovimentacaoEstoqueRepository movimentacaoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private FornecedorRepository fornecedorRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private Long fornecedorId;
    private Long empresaId;
    private Long produtoAId;
    private Long produtoBId;

    @Test
    void segundoItemSemEstoqueDeveDesfazerBaixaDoPrimeiroEMovimentacoes() {
        prepararCenario();

        assertThatThrownBy(() -> pedidoService.criar(new PedidoRequest(empresaId, List.of(
                        new ItemPedidoRequest(produtoAId, 2),
                        new ItemPedidoRequest(produtoBId, 2))), "teste@exemplo.com"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("SKU")
                .hasMessageContaining("disponível 1, solicitado 2");

        assertThat(produtoService.buscarPorId(produtoAId).estoque()).isEqualTo(5);
        assertThat(produtoService.buscarPorId(produtoBId).estoque()).isEqualTo(1);

        PageResponse<MovimentacaoResponse> movimentacoesA =
                produtoService.listarMovimentacoes(produtoAId, PageRequest.of(0, 20));
        assertThat(movimentacoesA.conteudo())
                .extracting(MovimentacaoResponse::tipo)
                .containsExactly(TipoMovimentacao.ENTRADA);

        assertThat(pedidoRepository.findAll(PedidoSpecifications.filtrar(empresaId, null))).isEmpty();
        assertThat(movimentacaoRepository.findAll().stream()
                .filter(m -> List.of(produtoAId, produtoBId).contains(m.getProduto().getId())))
                .noneMatch(m -> m.getTipo() == TipoMovimentacao.SAIDA_PEDIDO);
    }

    @Test
    void pedidoComTodosOsItensDisponiveisDeveSerConfirmado() {
        prepararCenario();

        PedidoResponse pedido = pedidoService.criar(new PedidoRequest(empresaId, List.of(
                new ItemPedidoRequest(produtoAId, 2),
                new ItemPedidoRequest(produtoBId, 1))), "teste@exemplo.com");

        assertThat(pedido.status()).isEqualTo(StatusPedido.CONFIRMADO);
        assertThat(pedido.empresa().id()).isEqualTo(empresaId);
        assertThat(pedido.empresa().nomeFantasia()).isEqualTo("Empresa Atomica");
        assertThat(pedido.total()).isEqualByComparingTo(new BigDecimal("30.00"));
        assertThat(produtoService.buscarPorId(produtoAId).estoque()).isEqualTo(3);
        assertThat(produtoService.buscarPorId(produtoBId).estoque()).isZero();
    }

    private void prepararCenario() {
        FornecedorResponse fornecedor = fornecedorService.criar(new FornecedorRequest(
                "Fornecedor Atomico", cpf(), "MG-1", java.time.LocalDate.of(1990, 5, 10),
                "contato@exemplo.com", "30130100"));
        fornecedorId = fornecedor.id();

        EmpresaResponse empresa = empresaService.criar(new EmpresaRequest(
                cnpj(), "Empresa Atomica", "30130100", java.util.Set.of(fornecedorId)));
        empresaId = empresa.id();

        ProdutoResponse a = produtoService.criar(new ProdutoRequest(sku(), "Produto A",
                new BigDecimal("10.00"), fornecedorId));
        produtoAId = a.id();
        ProdutoResponse b = produtoService.criar(new ProdutoRequest(sku(), "Produto B",
                new BigDecimal("10.00"), fornecedorId));
        produtoBId = b.id();
        assertThat(produtoAId).isLessThan(produtoBId);

        produtoService.registrarEntrada(produtoAId, new EntradaEstoqueRequest(5, null), "teste@exemplo.com");
        produtoService.registrarEntrada(produtoBId, new EntradaEstoqueRequest(1, null), "teste@exemplo.com");
    }

    @AfterEach
    void limpar() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            if (produtoAId != null && produtoBId != null) {
                movimentacaoRepository.deleteByProdutoIdIn(List.of(produtoAId, produtoBId));
            }
            if (empresaId != null) {
                pedidoRepository.deleteAll(pedidoRepository.findAll(PedidoSpecifications.filtrar(empresaId, null)));
                empresaRepository.deleteById(empresaId);
            }
            if (produtoAId != null && produtoBId != null) {
                produtoRepository.deleteAllById(List.of(produtoAId, produtoBId));
            }
            if (fornecedorId != null) {
                fornecedorRepository.deleteById(fornecedorId);
            }
        });
        fornecedorId = null;
        empresaId = null;
        produtoAId = null;
        produtoBId = null;
    }
}

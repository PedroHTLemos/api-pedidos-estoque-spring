package com.pedrolemos.estoque.service;

import static com.pedrolemos.estoque.support.DocumentosTestData.cnpj;
import static com.pedrolemos.estoque.support.DocumentosTestData.cpf;
import static com.pedrolemos.estoque.support.DominioTestData.sku;
import static org.assertj.core.api.Assertions.assertThat;

import com.pedrolemos.estoque.dto.empresa.EmpresaRequest;
import com.pedrolemos.estoque.dto.empresa.EmpresaResponse;
import com.pedrolemos.estoque.dto.estoque.EntradaEstoqueRequest;
import com.pedrolemos.estoque.dto.estoque.MovimentacaoResponse;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorRequest;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorResponse;
import com.pedrolemos.estoque.dto.pedido.ItemPedidoRequest;
import com.pedrolemos.estoque.dto.pedido.PedidoRequest;
import com.pedrolemos.estoque.dto.pedido.PedidoResponse;
import com.pedrolemos.estoque.dto.produto.ProdutoRequest;
import com.pedrolemos.estoque.dto.produto.ProdutoResponse;
import com.pedrolemos.estoque.exception.ConflitoException;
import com.pedrolemos.estoque.exception.RegraNegocioException;
import com.pedrolemos.estoque.model.TipoMovimentacao;
import com.pedrolemos.estoque.repository.EmpresaRepository;
import com.pedrolemos.estoque.repository.FornecedorRepository;
import com.pedrolemos.estoque.repository.MovimentacaoEstoqueRepository;
import com.pedrolemos.estoque.repository.PedidoRepository;
import com.pedrolemos.estoque.repository.PedidoSpecifications;
import com.pedrolemos.estoque.repository.ProdutoRepository;
import com.pedrolemos.estoque.support.IntegrationTest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class PedidoConcorrenciaTest {

    private static final String USUARIO = "teste@exemplo.com";
    private static final int THREADS = 20;
    private static final int ESTOQUE_DISPUTADO = 10;
    private static final int ESTOQUE_ALTO = 1000;
    private static final int QUANTIDADE_ITEM = 2;
    private static final int TIMEOUT_SEGUNDOS = 60;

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
    private final List<Long> produtoIds = new ArrayList<>();

    private record Resultado(Object valor, Throwable erro) {}

    @RepeatedTest(5)
    void disputaPeloUltimoEstoqueNaoDeveVenderAlemDoDisponivel() throws Exception {
        prepararEmpresa();
        long produtoId = criarProduto(ESTOQUE_DISPUTADO);

        List<Callable<Object>> tarefas = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            tarefas.add(() -> pedidoService.criar(pedidoDe(produtoId, 1), USUARIO));
        }
        List<Resultado> resultados = executarSimultaneamente(tarefas);

        assertThat(excecoesInesperadas(resultados, RegraNegocioException.class))
                .as("exceções inesperadas")
                .isEmpty();
        assertThat(sucessos(resultados)).isEqualTo(ESTOQUE_DISPUTADO);
        assertThat(comErro(resultados, RegraNegocioException.class)).isEqualTo(THREADS - ESTOQUE_DISPUTADO);
        assertThat(produtoService.buscarPorId(produtoId).estoque()).isZero();
        assertThat(contarMovimentacoes(produtoId, TipoMovimentacao.SAIDA_PEDIDO)).isEqualTo(ESTOQUE_DISPUTADO);
        verificarSaldosCoerentes(produtoId);
    }

    @RepeatedTest(5)
    void pedidosComOrdemCruzadaDeProdutosNaoDevemDarDeadlock() throws Exception {
        prepararEmpresa();
        long produtoA = criarProduto(ESTOQUE_ALTO);
        long produtoB = criarProduto(ESTOQUE_ALTO);

        List<Callable<Object>> tarefas = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            ItemPedidoRequest itemA = new ItemPedidoRequest(produtoA, QUANTIDADE_ITEM);
            ItemPedidoRequest itemB = new ItemPedidoRequest(produtoB, QUANTIDADE_ITEM);
            List<ItemPedidoRequest> itens = i % 2 == 0 ? List.of(itemA, itemB) : List.of(itemB, itemA);
            tarefas.add(() -> pedidoService.criar(new PedidoRequest(empresaId, itens), USUARIO));
        }
        List<Resultado> resultados = executarSimultaneamente(tarefas);

        assertThat(excecoesInesperadas(resultados, RegraNegocioException.class))
                .as("exceções inesperadas")
                .isEmpty();
        assertThat(sucessos(resultados)).isEqualTo(THREADS);
        int baixado = THREADS * QUANTIDADE_ITEM;
        assertThat(produtoService.buscarPorId(produtoA).estoque()).isEqualTo(ESTOQUE_ALTO - baixado);
        assertThat(produtoService.buscarPorId(produtoB).estoque()).isEqualTo(ESTOQUE_ALTO - baixado);
        verificarSaldosCoerentes(produtoA);
        verificarSaldosCoerentes(produtoB);
    }

    @RepeatedTest(5)
    void cancelamentoDuploDeveEstornarUmaUnicaVez() throws Exception {
        prepararEmpresa();
        long produtoId = criarProduto(ESTOQUE_DISPUTADO);
        Long pedidoId = pedidoService.criar(pedidoDe(produtoId, 3), USUARIO).id();

        List<Callable<Object>> tarefas = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            tarefas.add(() -> pedidoService.cancelar(pedidoId, USUARIO));
        }
        List<Resultado> resultados = executarSimultaneamente(tarefas);

        assertThat(excecoesInesperadas(resultados, ConflitoException.class))
                .as("exceções inesperadas")
                .isEmpty();
        assertThat(sucessos(resultados)).isEqualTo(1);
        assertThat(comErro(resultados, ConflitoException.class)).isEqualTo(1);
        assertThat(produtoService.buscarPorId(produtoId).estoque()).isEqualTo(ESTOQUE_DISPUTADO);
        assertThat(contarMovimentacoes(produtoId, TipoMovimentacao.ESTORNO_CANCELAMENTO)).isEqualTo(1);
        verificarSaldosCoerentes(produtoId);
    }

    @RepeatedTest(5)
    void entradasConcorrentesComBaixasDevemManterSaldoCoerente() throws Exception {
        prepararEmpresa();
        long produtoId = criarProduto(ESTOQUE_DISPUTADO);

        int entradas = THREADS / 2;
        List<Callable<Object>> tarefas = new ArrayList<>();
        for (int i = 0; i < entradas; i++) {
            tarefas.add(() -> produtoService.registrarEntrada(
                    produtoId, new EntradaEstoqueRequest(1, "compra"), USUARIO));
        }
        for (int i = 0; i < THREADS - entradas; i++) {
            tarefas.add(() -> pedidoService.criar(pedidoDe(produtoId, QUANTIDADE_ITEM), USUARIO));
        }
        List<Resultado> resultados = executarSimultaneamente(tarefas);

        assertThat(excecoesInesperadas(resultados, RegraNegocioException.class))
                .as("exceções inesperadas")
                .isEmpty();
        assertThat(resultados.subList(0, entradas)).allMatch(r -> r.erro() == null);
        long pedidosCriados = resultados.subList(entradas, THREADS).stream()
                .filter(r -> r.erro() == null)
                .count();
        int estoqueEsperado = ESTOQUE_DISPUTADO + entradas - (int) pedidosCriados * QUANTIDADE_ITEM;
        assertThat(produtoService.buscarPorId(produtoId).estoque()).isEqualTo(estoqueEsperado);
        assertThat(estoqueEsperado).isGreaterThanOrEqualTo(0);
        verificarSaldosCoerentes(produtoId);
    }

    private void prepararEmpresa() {
        FornecedorResponse fornecedor = fornecedorService.criar(new FornecedorRequest(
                "Fornecedor Concorrencia", cpf(), "MG-1", LocalDate.of(1990, 5, 10),
                "contato@exemplo.com", "30130100"));
        fornecedorId = fornecedor.id();

        EmpresaResponse empresa = empresaService.criar(new EmpresaRequest(
                cnpj(), "Empresa Concorrencia", "30130100", java.util.Set.of(fornecedorId)));
        empresaId = empresa.id();
    }

    private long criarProduto(int estoqueInicial) {
        ProdutoResponse produto = produtoService.criar(new ProdutoRequest(
                sku(), "Produto Concorrencia", new BigDecimal("10.00"), fornecedorId));
        produtoIds.add(produto.id());
        if (estoqueInicial > 0) {
            produtoService.registrarEntrada(produto.id(), new EntradaEstoqueRequest(estoqueInicial, null), USUARIO);
        }
        return produto.id();
    }

    private PedidoRequest pedidoDe(long produtoId, int quantidade) {
        return new PedidoRequest(empresaId, List.of(new ItemPedidoRequest(produtoId, quantidade)));
    }

    private List<Resultado> executarSimultaneamente(List<Callable<Object>> tarefas) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tarefas.size());
        CountDownLatch largada = new CountDownLatch(1);
        try {
            List<Future<Resultado>> futuros = new ArrayList<>();
            for (Callable<Object> tarefa : tarefas) {
                futuros.add(pool.submit(() -> {
                    largada.await();
                    try {
                        return new Resultado(tarefa.call(), null);
                    } catch (Throwable erro) {
                        return new Resultado(null, erro);
                    }
                }));
            }
            largada.countDown();
            List<Resultado> resultados = new ArrayList<>();
            for (Future<Resultado> futuro : futuros) {
                resultados.add(futuro.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS));
            }
            return resultados;
        } finally {
            pool.shutdownNow();
        }
    }

    private static List<String> excecoesInesperadas(List<Resultado> resultados,
                                                    Class<? extends Throwable> esperada) {
        return resultados.stream()
                .filter(r -> r.erro() != null && !esperada.isInstance(r.erro()))
                .map(r -> r.erro().getClass().getName() + ": " + r.erro().getMessage())
                .toList();
    }

    private static long sucessos(List<Resultado> resultados) {
        return resultados.stream().filter(r -> r.erro() == null).count();
    }

    private static long comErro(List<Resultado> resultados, Class<? extends Throwable> tipo) {
        return resultados.stream().filter(r -> tipo.isInstance(r.erro())).count();
    }

    private long contarMovimentacoes(long produtoId, TipoMovimentacao tipo) {
        return produtoService.listarMovimentacoes(produtoId, PageRequest.of(0, 500)).conteudo().stream()
                .filter(m -> m.tipo() == tipo)
                .count();
    }

    private void verificarSaldosCoerentes(long produtoId) {
        List<MovimentacaoResponse> movimentacoes = produtoService
                .listarMovimentacoes(produtoId, PageRequest.of(0, 500)).conteudo().stream()
                .sorted(Comparator.comparing(MovimentacaoResponse::id))
                .toList();
        int saldoEsperado = 0;
        for (MovimentacaoResponse m : movimentacoes) {
            saldoEsperado += m.tipo() == TipoMovimentacao.SAIDA_PEDIDO ? -m.quantidade() : m.quantidade();
            assertThat(m.saldoApos()).as("saldoApos da movimentação %s", m.id()).isEqualTo(saldoEsperado);
            assertThat(m.saldoApos()).as("saldoApos negativo na movimentação %s", m.id()).isGreaterThanOrEqualTo(0);
        }
    }

    @AfterEach
    void limpar() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            if (!produtoIds.isEmpty()) {
                movimentacaoRepository.deleteByProdutoIdIn(produtoIds);
            }
            if (empresaId != null) {
                pedidoRepository.deleteAll(pedidoRepository.findAll(PedidoSpecifications.filtrar(empresaId, null)));
                empresaRepository.deleteById(empresaId);
            }
            if (!produtoIds.isEmpty()) {
                produtoRepository.deleteAllById(produtoIds);
            }
            if (fornecedorId != null) {
                fornecedorRepository.deleteById(fornecedorId);
            }
        });
        fornecedorId = null;
        empresaId = null;
        produtoIds.clear();
    }
}

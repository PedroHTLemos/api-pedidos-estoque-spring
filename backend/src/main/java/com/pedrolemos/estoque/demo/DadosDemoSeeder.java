package com.pedrolemos.estoque.demo;

import com.pedrolemos.estoque.auth.AuthService;
import com.pedrolemos.estoque.demo.CatalogoDemo.EmpresaDemo;
import com.pedrolemos.estoque.demo.CatalogoDemo.FornecedorDemo;
import com.pedrolemos.estoque.demo.CatalogoDemo.ProdutoDemo;
import com.pedrolemos.estoque.domain.RegraFornecedorMenorNoParana;
import com.pedrolemos.estoque.dto.auth.RegistroRequest;
import com.pedrolemos.estoque.dto.estoque.EntradaEstoqueRequest;
import com.pedrolemos.estoque.dto.pedido.ItemPedidoRequest;
import com.pedrolemos.estoque.dto.pedido.PedidoRequest;
import com.pedrolemos.estoque.dto.pedido.PedidoResponse;
import com.pedrolemos.estoque.dto.produto.ProdutoRequest;
import com.pedrolemos.estoque.model.Empresa;
import com.pedrolemos.estoque.model.Fornecedor;
import com.pedrolemos.estoque.repository.EmpresaRepository;
import com.pedrolemos.estoque.repository.FornecedorRepository;
import com.pedrolemos.estoque.repository.UsuarioRepository;
import com.pedrolemos.estoque.service.PedidoService;
import com.pedrolemos.estoque.service.ProdutoService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@Profile("demo")
public class DadosDemoSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosDemoSeeder.class);

    static final String EMAIL_DEMO = "demo@example.com";
    static final String EMAIL_GESTOR = "gestor@example.com";
    static final int TOTAL_PEDIDOS = 15;
    static final List<Integer> INDICES_CANCELADOS = List.of(4, 11);
    static final long SEMENTE = 2026L;

    private final EmpresaRepository empresaRepository;
    private final FornecedorRepository fornecedorRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthService authService;
    private final ProdutoService produtoService;
    private final PedidoService pedidoService;
    private final RegraFornecedorMenorNoParana regraParana;
    private final TransactionTemplate transacao;
    private final String senha;

    public DadosDemoSeeder(EmpresaRepository empresaRepository,
                           FornecedorRepository fornecedorRepository,
                           UsuarioRepository usuarioRepository,
                           AuthService authService,
                           ProdutoService produtoService,
                           PedidoService pedidoService,
                           RegraFornecedorMenorNoParana regraParana,
                           PlatformTransactionManager transactionManager,
                           @Value("${app.demo.senha}") String senha) {
        this.empresaRepository = empresaRepository;
        this.fornecedorRepository = fornecedorRepository;
        this.usuarioRepository = usuarioRepository;
        this.authService = authService;
        this.produtoService = produtoService;
        this.pedidoService = pedidoService;
        this.regraParana = regraParana;
        this.transacao = new TransactionTemplate(transactionManager);
        this.senha = senha;
    }

    @Override
    public void run(ApplicationArguments args) {
        transacao.executeWithoutResult(status -> semear());
    }

    private void semear() {
        long existentes = empresaRepository.count();
        if (existentes > 0) {
            log.info("Dados de demonstração não criados: o banco já possui {} empresa(s).", existentes);
            return;
        }

        criarUsuarios();
        GeradorDocumentosDemo documentos = new GeradorDocumentosDemo(SEMENTE);
        List<Fornecedor> fornecedores = criarFornecedores(documentos);
        List<Empresa> empresas = criarEmpresas(documentos, fornecedores);

        Map<Long, Integer> saldos = new LinkedHashMap<>();
        Map<Long, Long> fornecedorDoProduto = new LinkedHashMap<>();
        Set<Long> ativos = new HashSet<>();
        criarProdutos(fornecedores, saldos, fornecedorDoProduto, ativos);

        List<PedidoSemeado> pedidos = criarPedidos(empresas, saldos, fornecedorDoProduto, ativos);
        for (int indice : INDICES_CANCELADOS) {
            if (indice < pedidos.size()) {
                PedidoSemeado pedido = pedidos.get(indice);
                pedidoService.cancelar(pedido.id(), pedido.usuario());
            }
        }

        log.info("Dados de demonstração criados: {} empresas, {} fornecedores, {} produtos, {} pedidos ({} cancelados).",
                empresas.size(), fornecedores.size(), saldos.size(), pedidos.size(),
                INDICES_CANCELADOS.stream().filter(i -> i < pedidos.size()).count());
    }

    private void criarUsuarios() {
        criarUsuarioSeNaoExistir(EMAIL_DEMO, "Usuário Demonstração");
        criarUsuarioSeNaoExistir(EMAIL_GESTOR, "Gestor Demonstração");
    }

    private void criarUsuarioSeNaoExistir(String email, String nome) {
        if (!usuarioRepository.existsByEmail(email)) {
            authService.registrar(new RegistroRequest(nome, email, senha));
        }
    }

    private List<Fornecedor> criarFornecedores(GeradorDocumentosDemo documentos) {
        List<Fornecedor> criados = new ArrayList<>();
        for (int i = 0; i < CatalogoDemo.FORNECEDORES.size(); i++) {
            FornecedorDemo dados = CatalogoDemo.FORNECEDORES.get(i);
            Fornecedor fornecedor = new Fornecedor();
            fornecedor.setNome(dados.nome());
            fornecedor.setEmail("fornecedor%02d@example.com".formatted(i + 1));
            fornecedor.setCep(dados.cep());
            if (dados.pessoaFisica()) {
                fornecedor.setCpfCnpj(documentos.cpf());
                fornecedor.setRg(dados.rg());
                fornecedor.setDataNascimento(dados.nascimentoSePessoaFisica());
            } else {
                fornecedor.setCpfCnpj(documentos.cnpj());
            }
            criados.add(fornecedorRepository.save(fornecedor));
        }
        return criados;
    }

    private List<Empresa> criarEmpresas(GeradorDocumentosDemo documentos, List<Fornecedor> fornecedores) {
        List<Empresa> criadas = new ArrayList<>();
        for (EmpresaDemo dados : CatalogoDemo.EMPRESAS) {
            Set<Fornecedor> vinculos = dados.fornecedores().stream()
                    .map(fornecedores::get)
                    .collect(Collectors.toCollection(HashSet::new));
            regraParana.validarVinculos(dados.uf(), vinculos);

            Empresa empresa = new Empresa();
            empresa.setCnpj(documentos.cnpj());
            empresa.setNomeFantasia(dados.nome());
            empresa.setCep(dados.cep());
            empresa.setUf(dados.uf());
            empresa.setFornecedores(vinculos);
            criadas.add(empresaRepository.save(empresa));
        }
        return criadas;
    }

    private void criarProdutos(List<Fornecedor> fornecedores, Map<Long, Integer> saldos,
                               Map<Long, Long> fornecedorDoProduto, Set<Long> ativos) {
        for (int i = 0; i < CatalogoDemo.PRODUTOS.size(); i++) {
            ProdutoDemo dados = CatalogoDemo.PRODUTOS.get(i);
            long fornecedorId = fornecedores.get(dados.fornecedor()).getId();
            Long produtoId = produtoService.criar(new ProdutoRequest(
                    "PRD-%04d".formatted(i + 1), dados.nome(), dados.precoDecimal(), fornecedorId)).id();
            if (dados.estoque() > 0) {
                produtoService.registrarEntrada(produtoId,
                        new EntradaEstoqueRequest(dados.estoque(), "Carga inicial de demonstração"), EMAIL_DEMO);
            }
            if (!dados.ativo()) {
                produtoService.desativar(produtoId);
            } else {
                ativos.add(produtoId);
            }
            saldos.put(produtoId, dados.estoque());
            fornecedorDoProduto.put(produtoId, fornecedorId);
        }
    }

    private List<PedidoSemeado> criarPedidos(List<Empresa> empresas, Map<Long, Integer> saldos,
                                             Map<Long, Long> fornecedorDoProduto, Set<Long> ativos) {
        Random random = new Random(SEMENTE);
        List<PedidoSemeado> criados = new ArrayList<>();
        for (int n = 0; n < TOTAL_PEDIDOS; n++) {
            Empresa empresa = empresas.get(n % empresas.size());
            Set<Long> fornecedoresDaEmpresa = empresa.getFornecedores().stream()
                    .map(Fornecedor::getId)
                    .collect(Collectors.toSet());

            List<Long> candidatos = new ArrayList<>(saldos.keySet().stream()
                    .filter(id -> ativos.contains(id)
                            && saldos.get(id) > 0
                            && fornecedoresDaEmpresa.contains(fornecedorDoProduto.get(id)))
                    .toList());
            if (candidatos.isEmpty()) {
                log.warn("Pedido de demonstração ignorado para a empresa {}: sem produtos disponíveis.",
                        empresa.getNomeFantasia());
                continue;
            }

            Collections.shuffle(candidatos, random);
            int quantidadeItens = Math.min(candidatos.size(), 1 + random.nextInt(5));
            List<ItemPedidoRequest> itens = new ArrayList<>();
            for (Long produtoId : candidatos.subList(0, quantidadeItens)) {
                int saldo = saldos.get(produtoId);
                int quantidade = 1 + random.nextInt(Math.min(3, saldo));
                saldos.put(produtoId, saldo - quantidade);
                itens.add(new ItemPedidoRequest(produtoId, quantidade));
            }

            String usuario = n % 3 == 0 ? EMAIL_GESTOR : EMAIL_DEMO;
            PedidoResponse pedido = pedidoService.criar(new PedidoRequest(empresa.getId(), itens), usuario);
            criados.add(new PedidoSemeado(pedido.id(), usuario));
        }
        return criados;
    }

    private record PedidoSemeado(Long id, String usuario) {}
}

package com.pedrolemos.estoque.controller;

import static com.pedrolemos.estoque.support.AuthTestSupport.obterToken;
import static com.pedrolemos.estoque.support.DocumentosTestData.cnpj;
import static com.pedrolemos.estoque.support.DominioTestData.criarFornecedor;
import static com.pedrolemos.estoque.support.DominioTestData.entrada;
import static com.pedrolemos.estoque.support.DominioTestData.sku;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.pedrolemos.estoque.model.Empresa;
import com.pedrolemos.estoque.model.Fornecedor;
import com.pedrolemos.estoque.model.Pedido;
import com.pedrolemos.estoque.model.StatusPedido;
import com.pedrolemos.estoque.repository.EmpresaRepository;
import com.pedrolemos.estoque.repository.FornecedorRepository;
import com.pedrolemos.estoque.repository.PedidoRepository;
import com.pedrolemos.estoque.support.IntegrationTest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class PainelControllerTest {

    private static final String PREFIXO_PRIMEIRO = "AAAA Painel ";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private FornecedorRepository fornecedorRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Test
    void semTokenDeveRetornar401() throws Exception {
        mvc.perform(get("/painel"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRefletirCadastrosEstoqueECriticoEPedidosComDeltasExatos() throws Exception {
        String token = obterToken(mvc);
        Painel antes = ler(token);

        long fornecedorPj = criarFornecedorPj(token);
        criarFornecedor(mvc, token);
        Fornecedor fornecedorEntidade = fornecedorRepository.findById(fornecedorPj).orElseThrow();
        Empresa empresa = new Empresa();
        empresa.setCnpj(cnpj());
        empresa.setNomeFantasia("Empresa do Painel");
        empresa.setCep("30130100");
        empresa.setUf("MG");
        empresa.setFornecedores(new HashSet<>(List.of(fornecedorEntidade)));
        empresaRepository.save(empresa);

        String skuZerado = sku();
        String skuComSaldo = sku();
        String skuInativo = sku();
        long zerado = criarProduto(token, fornecedorPj, PREFIXO_PRIMEIRO + skuZerado, skuZerado, "10.00");
        long comSaldo = criarProduto(token, fornecedorPj, "Parafuso " + skuComSaldo, skuComSaldo, "10.00");
        long inativo = criarProduto(token, fornecedorPj, "Porca " + skuInativo, skuInativo, "10.00");
        entrada(mvc, token, comSaldo, 5);
        mvc.perform(delete("/produtos/" + inativo).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        long outro = criarProduto(token, fornecedorPj, "Arruela " + sku(), sku(), "7.50");
        entrada(mvc, token, outro, 10);

        long pedidoConfirmado = criarPedido(token, empresa.getId(),
                "[{\"produtoId\": " + comSaldo + ", \"quantidade\": 2}, {\"produtoId\": " + outro + ", \"quantidade\": 4}]");
        long pedidoCancelado = criarPedido(token, empresa.getId(),
                "[{\"produtoId\": " + comSaldo + ", \"quantidade\": 1}]");
        mvc.perform(post("/pedidos/" + pedidoCancelado + "/cancelamento").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        Pedido outroMes = new Pedido(empresaRepository.findById(empresa.getId()).orElseThrow(),
                StatusPedido.CONFIRMADO, "teste", LocalDateTime.of(2026, 5, 20, 10, 0));
        outroMes.setTotal(new BigDecimal("999.00"));
        pedidoRepository.save(outroMes);

        Painel depois = ler(token);

        assertThat(depois.fornecedores() - antes.fornecedores()).isEqualTo(2);
        assertThat(depois.pessoasFisicas() - antes.pessoasFisicas()).isEqualTo(1);
        assertThat(depois.empresas() - antes.empresas()).isEqualTo(1);
        assertThat(depois.produtosAtivos() - antes.produtosAtivos()).isEqualTo(3);
        assertThat(depois.semEstoque() - antes.semEstoque()).isEqualTo(1);
        assertThat(depois.pedidosMes() - antes.pedidosMes()).isEqualTo(1);
        assertThat(depois.faturado().subtract(antes.faturado())).isEqualByComparingTo("50.00");

        List<Object> critico = depois.json().read("$.estoqueCritico[?(@.sku == '%s')].estoque".formatted(skuZerado));
        assertThat(critico).containsExactly(0);
        List<Object> inativoNoCritico = depois.json().read("$.estoqueCritico[?(@.sku == '%s')]".formatted(skuInativo));
        assertThat(inativoNoCritico).isEmpty();

        assertThat(depois.json().<List<Integer>>read(
                "$.pedidosRecentes[?(@.id == %d)].quantidadeItens".formatted(pedidoConfirmado)))
                .containsExactly(2);
        assertThat(depois.json().<List<String>>read(
                "$.pedidosRecentes[?(@.id == %d)].status".formatted(pedidoCancelado)))
                .containsExactly("CANCELADO");
        assertThat(depois.json().<List<Integer>>read(
                "$.pedidosRecentes[?(@.id == %d)].quantidadeItens".formatted(pedidoCancelado)))
                .containsExactly(1);
    }

    private Painel ler(String token) throws Exception {
        String json = mvc.perform(get("/painel").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        DocumentContext ctx = JsonPath.parse(json);
        return new Painel(
                longDe(ctx, "$.empresas"),
                longDe(ctx, "$.fornecedores.total"),
                longDe(ctx, "$.fornecedores.pessoasFisicas"),
                longDe(ctx, "$.produtos.ativos"),
                longDe(ctx, "$.produtos.semEstoque"),
                longDe(ctx, "$.pedidosNoMes.quantidade"),
                new BigDecimal(ctx.read("$.pedidosNoMes.faturado", Number.class).toString()),
                ctx);
    }

    private static long longDe(DocumentContext ctx, String caminho) {
        return ((Number) ctx.read(caminho)).longValue();
    }

    private long criarFornecedorPj(String token) throws Exception {
        String resposta = mvc.perform(post("/fornecedores")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Fornecedor PJ do Painel", "cpfCnpj": "%s", "email": "pj@exemplo.com", "cep": "30130100"}
                                """.formatted(cnpj())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private long criarProduto(String token, long fornecedorId, String nome, String sku, String preco) throws Exception {
        String resposta = mvc.perform(post("/produtos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku": "%s", "nome": "%s", "preco": %s, "fornecedorId": %d}
                                """.formatted(sku, nome, preco, fornecedorId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private long criarPedido(String token, long empresaId, String itensJson) throws Exception {
        String resposta = mvc.perform(post("/pedidos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empresaId\": " + empresaId + ", \"itens\": " + itensJson + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private record Painel(long empresas, long fornecedores, long pessoasFisicas, long produtosAtivos,
                          long semEstoque, long pedidosMes, BigDecimal faturado, DocumentContext json) {}
}

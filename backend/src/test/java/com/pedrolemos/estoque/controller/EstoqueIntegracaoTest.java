package com.pedrolemos.estoque.controller;

import static com.pedrolemos.estoque.support.AuthTestSupport.obterToken;
import static com.pedrolemos.estoque.support.DominioTestData.criarEmpresa;
import static com.pedrolemos.estoque.support.DominioTestData.criarFornecedor;
import static com.pedrolemos.estoque.support.DominioTestData.criarProduto;
import static com.pedrolemos.estoque.support.DominioTestData.criarProdutoComSku;
import static com.pedrolemos.estoque.support.DominioTestData.entrada;
import static com.pedrolemos.estoque.support.DominioTestData.pedidoJson;
import static com.pedrolemos.estoque.support.DominioTestData.sku;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.pedrolemos.estoque.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class EstoqueIntegracaoTest {

    private static final String AUTH = "Authorization";

    @Autowired
    private MockMvc mvc;

    @Test
    void produtoNovoDeveNascerComEstoqueZeroComLocation() throws Exception {
        String token = obterToken(mvc);
        long fornecedorId = criarFornecedor(mvc, token);

        mvc.perform(post("/produtos")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku": "%s", "nome": "Caneta", "preco": 10.50, "fornecedorId": %d}
                                """.formatted(sku(), fornecedorId)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/produtos/")))
                .andExpect(jsonPath("$.estoque").value(0))
                .andExpect(jsonPath("$.ativo").value(true));
    }

    @Test
    void entradaDeQuantidadeZeroDeveRetornar400() throws Exception {
        String token = obterToken(mvc);
        long produtoId = criarProduto(mvc, token, criarFornecedor(mvc, token), "10.50");

        mvc.perform(post("/produtos/" + produtoId + "/entradas")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantidade\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[*].campo", hasSize(1)));
    }

    @Test
    void entradaDeveRegistrarMovimentacaoComSaldo() throws Exception {
        String token = obterToken(mvc);
        long produtoId = criarProduto(mvc, token, criarFornecedor(mvc, token), "10.50");

        mvc.perform(post("/produtos/" + produtoId + "/entradas")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantidade\": 5, \"observacao\": \"compra\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("ENTRADA"))
                .andExpect(jsonPath("$.saldoApos").value(5))
                .andExpect(jsonPath("$.usuario").isNotEmpty());
    }

    @Test
    void pedidoDeveBaixarEstoqueRegistrarSaidaECalcularTotal() throws Exception {
        String token = obterToken(mvc);
        long fornecedorId = criarFornecedor(mvc, token);
        long empresaId = criarEmpresa(mvc, token, fornecedorId);
        long produtoId = criarProduto(mvc, token, fornecedorId, "10.50");
        entrada(mvc, token, produtoId, 5);

        mvc.perform(post("/pedidos")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoJson(empresaId, produtoId, 3)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/pedidos/")))
                .andExpect(jsonPath("$.status").value("CONFIRMADO"))
                .andExpect(jsonPath("$.total").value(31.5))
                .andExpect(jsonPath("$.itens[0].precoUnitario").value(10.5))
                .andExpect(jsonPath("$.itens[0].subtotal").value(31.5));

        mvc.perform(get("/produtos/" + produtoId).header(AUTH, "Bearer " + token))
                .andExpect(jsonPath("$.estoque").value(2));

        mvc.perform(get("/produtos/" + produtoId + "/movimentacoes").header(AUTH, "Bearer " + token))
                .andExpect(jsonPath("$.conteudo[0].tipo").value("SAIDA_PEDIDO"))
                .andExpect(jsonPath("$.conteudo[0].saldoApos").value(2))
                .andExpect(jsonPath("$.conteudo[0].pedidoId").isNumber());
    }

    @Test
    void precoDoItemDeveSerCopiadoNoMomentoDoPedido() throws Exception {
        String token = obterToken(mvc);
        long fornecedorId = criarFornecedor(mvc, token);
        long empresaId = criarEmpresa(mvc, token, fornecedorId);
        long produtoId = criarProduto(mvc, token, fornecedorId, "10.50");
        entrada(mvc, token, produtoId, 5);

        String pedido = mvc.perform(post("/pedidos")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoJson(empresaId, produtoId, 1)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long pedidoId = ((Number) JsonPath.read(pedido, "$.id")).longValue();

        mvc.perform(put("/produtos/" + produtoId)
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"Caneta\", \"preco\": 99.99, \"ativo\": true}"))
                .andExpect(status().isOk());

        mvc.perform(get("/pedidos/" + pedidoId).header(AUTH, "Bearer " + token))
                .andExpect(jsonPath("$.itens[0].precoUnitario").value(10.5))
                .andExpect(jsonPath("$.total").value(10.5));
    }

    @Test
    void estoqueInsuficienteDeveRetornar422ComSaldoEPedidido() throws Exception {
        String token = obterToken(mvc);
        long fornecedorId = criarFornecedor(mvc, token);
        long empresaId = criarEmpresa(mvc, token, fornecedorId);
        long produtoId = criarProdutoComSku(mvc, token, fornecedorId, "ESC-001", "10.50");
        entrada(mvc, token, produtoId, 2);

        mvc.perform(post("/pedidos")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoJson(empresaId, produtoId, 3)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail", containsString("SKU ESC-001")))
                .andExpect(jsonPath("$.detail", containsString("disponível 2, solicitado 3")));
    }

    @Test
    void produtoInativoDeveRetornar422() throws Exception {
        String token = obterToken(mvc);
        long fornecedorId = criarFornecedor(mvc, token);
        long empresaId = criarEmpresa(mvc, token, fornecedorId);
        long produtoId = criarProduto(mvc, token, fornecedorId, "10.50");
        entrada(mvc, token, produtoId, 5);
        mvc.perform(delete("/produtos/" + produtoId).header(AUTH, "Bearer " + token))
                .andExpect(status().isNoContent());

        mvc.perform(post("/pedidos")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoJson(empresaId, produtoId, 1)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail", containsString("inativo")));
    }

    @Test
    void produtoDeFornecedorNaoVinculadoDeveRetornar422ComOSku() throws Exception {
        String token = obterToken(mvc);
        long fornecedorVinculado = criarFornecedor(mvc, token);
        long fornecedorOutro = criarFornecedor(mvc, token);
        long empresaId = criarEmpresa(mvc, token, fornecedorVinculado);
        long produtoId = criarProdutoComSku(mvc, token, fornecedorOutro, "NAO-VINC", "5.00");
        entrada(mvc, token, produtoId, 5);

        mvc.perform(post("/pedidos")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoJson(empresaId, produtoId, 1)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail", containsString("NAO-VINC")));
    }

    @Test
    void itemDuplicadoNoPedidoDeveRetornar400() throws Exception {
        String token = obterToken(mvc);
        long fornecedorId = criarFornecedor(mvc, token);
        long empresaId = criarEmpresa(mvc, token, fornecedorId);
        long produtoId = criarProduto(mvc, token, fornecedorId, "10.50");
        entrada(mvc, token, produtoId, 5);

        mvc.perform(post("/pedidos")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"empresaId": %d, "itens": [{"produtoId": %d, "quantidade": 1},
                                 {"produtoId": %d, "quantidade": 1}]}
                                """.formatted(empresaId, produtoId, produtoId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("repetidos")));
    }

    @Test
    void cancelarDeveDevolverEstoqueERegistrarEstorno() throws Exception {
        String token = obterToken(mvc);
        long fornecedorId = criarFornecedor(mvc, token);
        long empresaId = criarEmpresa(mvc, token, fornecedorId);
        long produtoId = criarProduto(mvc, token, fornecedorId, "10.50");
        entrada(mvc, token, produtoId, 5);
        String pedido = mvc.perform(post("/pedidos")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoJson(empresaId, produtoId, 3)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long pedidoId = ((Number) JsonPath.read(pedido, "$.id")).longValue();

        mvc.perform(post("/pedidos/" + pedidoId + "/cancelamento").header(AUTH, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"))
                .andExpect(jsonPath("$.canceladoEm").isNotEmpty());

        mvc.perform(get("/produtos/" + produtoId).header(AUTH, "Bearer " + token))
                .andExpect(jsonPath("$.estoque").value(5));

        mvc.perform(get("/produtos/" + produtoId + "/movimentacoes").header(AUTH, "Bearer " + token))
                .andExpect(jsonPath("$.conteudo[0].tipo").value("ESTORNO_CANCELAMENTO"))
                .andExpect(jsonPath("$.conteudo[0].saldoApos").value(5))
                .andExpect(jsonPath("$.conteudo[1].tipo").value("SAIDA_PEDIDO"))
                .andExpect(jsonPath("$.conteudo[1].saldoApos").value(2))
                .andExpect(jsonPath("$.conteudo[2].tipo").value("ENTRADA"))
                .andExpect(jsonPath("$.conteudo[2].saldoApos").value(5));
    }

    @Test
    void cancelarDuasVezesDeveRetornar409() throws Exception {
        String token = obterToken(mvc);
        long fornecedorId = criarFornecedor(mvc, token);
        long empresaId = criarEmpresa(mvc, token, fornecedorId);
        long produtoId = criarProduto(mvc, token, fornecedorId, "10.50");
        entrada(mvc, token, produtoId, 5);
        String pedido = mvc.perform(post("/pedidos")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoJson(empresaId, produtoId, 1)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long pedidoId = ((Number) JsonPath.read(pedido, "$.id")).longValue();
        mvc.perform(post("/pedidos/" + pedidoId + "/cancelamento").header(AUTH, "Bearer " + token))
                .andExpect(status().isOk());

        mvc.perform(post("/pedidos/" + pedidoId + "/cancelamento").header(AUTH, "Bearer " + token))
                .andExpect(status().isConflict());
    }

    @Test
    void cancelarPedidoInexistenteDeveRetornar404() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(post("/pedidos/999999999/cancelamento").header(AUTH, "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void excluirFornecedorComProdutoDeveRetornar409() throws Exception {
        String token = obterToken(mvc);
        long fornecedorId = criarFornecedor(mvc, token);
        criarProduto(mvc, token, fornecedorId, "10.50");

        mvc.perform(delete("/fornecedores/" + fornecedorId).header(AUTH, "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("produtos")));
    }

    @Test
    void excluirEmpresaComPedidoDeveRetornar409() throws Exception {
        String token = obterToken(mvc);
        long fornecedorId = criarFornecedor(mvc, token);
        long empresaId = criarEmpresa(mvc, token, fornecedorId);
        long produtoId = criarProduto(mvc, token, fornecedorId, "10.50");
        entrada(mvc, token, produtoId, 1);
        mvc.perform(post("/pedidos")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoJson(empresaId, produtoId, 1)))
                .andExpect(status().isCreated());

        mvc.perform(delete("/empresas/" + empresaId).header(AUTH, "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("pedidos")));
    }

    @Test
    void rotasDeDominioSemTokenDevemRetornar401() throws Exception {
        mvc.perform(get("/produtos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/pedidos")).andExpect(status().isUnauthorized());
    }
}

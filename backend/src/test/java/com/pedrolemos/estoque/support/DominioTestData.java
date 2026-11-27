package com.pedrolemos.estoque.support;

import static com.pedrolemos.estoque.support.DocumentosTestData.cnpj;
import static com.pedrolemos.estoque.support.DocumentosTestData.cpf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.Arrays;
import java.util.Locale;
import java.util.StringJoiner;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

public final class DominioTestData {

    private DominioTestData() {}

    public static String sku() {
        return "SKU" + UUID.randomUUID().toString().substring(0, 10).toUpperCase(Locale.ROOT);
    }

    public static long criarFornecedor(MockMvc mvc, String token) throws Exception {
        String resposta = mvc.perform(post("/fornecedores")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Fornecedor Estoque", "cpfCnpj": "%s", "rg": "MG-1",
                                 "dataNascimento": "1990-05-10", "email": "contato@exemplo.com", "cep": "30130100"}
                                """.formatted(cpf())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    public static long criarEmpresa(MockMvc mvc, String token, Long... fornecedorIds) throws Exception {
        StringJoiner ids = new StringJoiner(", ", "[", "]");
        Arrays.stream(fornecedorIds).forEach(id -> ids.add(id.toString()));
        String resposta = mvc.perform(post("/empresas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cnpj": "%s", "nomeFantasia": "Empresa Estoque", "cep": "30130100", "fornecedorIds": %s}
                                """.formatted(cnpj(), ids)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    public static long criarProduto(MockMvc mvc, String token, long fornecedorId, String preco) throws Exception {
        return criarProdutoComSku(mvc, token, fornecedorId, sku(), preco);
    }

    public static long criarProdutoComSku(MockMvc mvc, String token, long fornecedorId, String sku, String preco)
            throws Exception {
        String resposta = mvc.perform(post("/produtos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku": "%s", "nome": "Produto %s", "preco": %s, "fornecedorId": %d}
                                """.formatted(sku, sku, preco, fornecedorId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    public static void entrada(MockMvc mvc, String token, long produtoId, int quantidade) throws Exception {
        mvc.perform(post("/produtos/" + produtoId + "/entradas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantidade\": " + quantidade + ", \"observacao\": \"compra\"}"))
                .andExpect(status().isCreated());
    }

    public static String pedidoJson(long empresaId, long produtoId, int quantidade) {
        return "{\"empresaId\": " + empresaId + ", \"itens\": [{\"produtoId\": " + produtoId
                + ", \"quantidade\": " + quantidade + "}]}";
    }
}

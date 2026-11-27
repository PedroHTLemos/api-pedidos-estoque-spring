package com.pedrolemos.estoque.controller;

import static com.pedrolemos.estoque.support.AuthTestSupport.obterToken;
import static com.pedrolemos.estoque.support.DocumentosTestData.cnpj;
import static com.pedrolemos.estoque.support.DocumentosTestData.cpf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.pedrolemos.estoque.support.IntegrationTest;
import java.util.List;
import java.util.StringJoiner;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class RegraParanaCepIntegracaoTest {

    private static final String AUTH = "Authorization";

    @Autowired
    private MockMvc mvc;

    @Test
    void empresaParanaenseComMenorDeIdadeDeveRetornar422ComONome() throws Exception {
        String token = obterToken(mvc);
        criarFornecedor(token, "Joana Menor", "2012-03-10", "30130100");

        long menorId = idDoUltimoFornecedor(token, "Joana Menor");

        mvc.perform(post("/empresas")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empresaJson(cnpj(), "Empresa PR", "80010000", List.of(menorId))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail", containsString("Joana Menor")));
    }

    @Test
    void empresaParanaenseComMaiorDeIdadeDeveRetornar201ComUf() throws Exception {
        String token = obterToken(mvc);
        criarFornecedor(token, "Adulto Paranaense", "1990-05-10", "30130100");
        long adultoId = idDoUltimoFornecedor(token, "Adulto Paranaense");

        mvc.perform(post("/empresas")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empresaJson(cnpj(), "Empresa PR Adulta", "80010000", List.of(adultoId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.uf").value("PR"));
    }

    @Test
    void empresaMineiraComMenorDeIdadeDeveRetornar201ComUfMG() throws Exception {
        String token = obterToken(mvc);
        criarFornecedor(token, "Menor Mineiro", "2012-03-10", "30130100");
        long menorId = idDoUltimoFornecedor(token, "Menor Mineiro");

        mvc.perform(post("/empresas")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empresaJson(cnpj(), "Empresa MG", "30130100", List.of(menorId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.uf").value("MG"));
    }

    @Test
    void trocarCepParaParanaComMenorVinculadoDeveRetornar422() throws Exception {
        String token = obterToken(mvc);
        criarFornecedor(token, "Vinculado Menor", "2012-03-10", "30130100");
        long menorId = idDoUltimoFornecedor(token, "Vinculado Menor");
        String respostaEmpresa = mvc.perform(post("/empresas")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empresaJson(cnpj(), "Empresa Mudanca", "30130100", List.of(menorId))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long empresaId = ((Number) JsonPath.read(respostaEmpresa, "$.id")).longValue();

        mvc.perform(put("/empresas/" + empresaId)
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nomeFantasia": "Empresa Mudanca", "cep": "80010000", "fornecedorIds": [%d]}
                                """.formatted(menorId)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail", containsString("Vinculado Menor")));
    }

    @Test
    void alterarDataParaMenorDeIdadeDeFornecedorVinculadoAParanaDeveRetornar422() throws Exception {
        String token = obterToken(mvc);
        criarFornecedor(token, "Adulto Vinculado", "1990-05-10", "30130100");
        long adultoId = idDoUltimoFornecedor(token, "Adulto Vinculado");
        mvc.perform(post("/empresas")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empresaJson(cnpj(), "Empresa Paranaense", "80010000", List.of(adultoId))))
                .andExpect(status().isCreated());

        mvc.perform(put("/fornecedores/" + adultoId)
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Adulto Vinculado", "rg": "MG-1", "dataNascimento": "2015-01-01",
                                 "email": "contato@exemplo.com", "cep": "30130100"}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail", containsString("Adulto Vinculado")));
    }

    @Test
    void cepInexistenteNaCriacaoDeEmpresaDeveRetornar422() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(post("/empresas")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empresaJson(cnpj(), "Empresa CEP Ruim", "99999999", List.of())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail", containsString("99999999")));
    }

    @Test
    void servicoDeCepIndisponivelDeveRetornar503ComProblemDetail() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(post("/empresas")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empresaJson(cnpj(), "Empresa Sem Servico", "11111111", List.of())))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    void cepInexistenteNaCriacaoDeFornecedorDeveRetornar422() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(post("/fornecedores")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fornecedorJson(cpf(), "Fornecedor CEP Ruim", "99999999"))
                )
                .andExpect(status().isUnprocessableEntity());
    }

    private void criarFornecedor(String token, String nome, String nascimento, String cep) throws Exception {
        mvc.perform(post("/fornecedores")
                        .header(AUTH, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fornecedorJsonCompleto(cpf(), nome, nascimento, cep)))
                .andExpect(status().isCreated());
    }

    private long idDoUltimoFornecedor(String token, String nome) throws Exception {
        String resposta = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/fornecedores").param("nome", nome).param("sort", "id,desc")
                        .header(AUTH, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.conteudo[0].id")).longValue();
    }

    private static String fornecedorJson(String cpfCnpj, String nome, String cep) {
        return fornecedorJsonCompleto(cpfCnpj, nome, "1990-05-10", cep);
    }

    private static String fornecedorJsonCompleto(String cpfCnpj, String nome, String nascimento, String cep) {
        return """
                {"nome": "%s", "cpfCnpj": "%s", "rg": "MG-1", "dataNascimento": "%s",
                 "email": "contato@exemplo.com", "cep": "%s"}
                """.formatted(nome, cpfCnpj, nascimento, cep);
    }

    private static String empresaJson(String cnpj, String nomeFantasia, String cep, List<Long> fornecedorIds) {
        StringJoiner ids = new StringJoiner(", ", "[", "]");
        fornecedorIds.forEach(id -> ids.add(id.toString()));
        return """
                {"cnpj": "%s", "nomeFantasia": "%s", "cep": "%s", "fornecedorIds": %s}
                """.formatted(cnpj, nomeFantasia, cep, ids);
    }
}

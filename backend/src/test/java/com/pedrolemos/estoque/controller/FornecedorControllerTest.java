package com.pedrolemos.estoque.controller;

import static com.pedrolemos.estoque.support.DocumentosTestData.cnpj;
import static com.pedrolemos.estoque.support.DocumentosTestData.cpf;
import static com.pedrolemos.estoque.support.DocumentosTestData.mascararCpf;
import static com.pedrolemos.estoque.support.DocumentosTestData.trocarUltimoDigito;
import static com.pedrolemos.estoque.support.AuthTestSupport.obterToken;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.pedrolemos.estoque.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class FornecedorControllerTest {

    private static final String BASE = "/fornecedores";

    @Autowired
    private MockMvc mvc;

    @Test
    void criarPessoaFisicaValidaDeveRetornar201ComLocationECorpoLimpo() throws Exception {
        String token = obterToken(mvc);
        String cpf = cpf();

        mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fornecedorJson(mascararCpf(cpf), "MG-123", "1990-05-10", "12345-678")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern(".*/fornecedores/\\d+")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.cpfCnpj").value(cpf))
                .andExpect(jsonPath("$.cep").value("12345678"))
                .andExpect(jsonPath("$.empresas").isArray());
    }

    @Test
    void validacaoInvalidaDeveRetornar400ComErrosPorCampo() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fornecedorJson(cpf(), "MG-123", "1990-05-10", "123")
                                .replace("\"email\": \"contato@exemplo.com\"", "\"email\": \"nao-e-email\"")
                                .replace("\"nome\": \"Fornecedor Teste\"", "\"nome\": \"\"")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erros[*].campo", hasItems("nome", "email", "cep")));
    }

    @Test
    void cpfComDigitoVerificadorErradoDeveRetornar400() throws Exception {
        String token = obterToken(mvc);
        String cpfInvalido = trocarUltimoDigito(cpf());

        mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fornecedorJson(cpfInvalido, "MG-123", "1990-05-10", "12345678")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[*].campo", hasItems("cpfCnpj")));
    }

    @Test
    void cpfCnpjDuplicadoDeveRetornar409() throws Exception {
        String token = obterToken(mvc);
        String cpf = cpf();
        criarPessoaFisica(token, cpf);

        mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fornecedorJson(mascararCpf(cpf), "MG-999", "1985-01-01", "12345678")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void pessoaFisicaSemRgDeveRetornar422() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fornecedorJson(cpf(), null, "1990-05-10", "12345678")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void pessoaFisicaSemDataNascimentoDeveRetornar422() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fornecedorJson(cpf(), "MG-123", null, "12345678")))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void dataNascimentoFuturaDeveRetornar400() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fornecedorJson(cpf(), "MG-123", "2999-01-01", "12345678")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[*].campo", hasItems("dataNascimento")));
    }

    @Test
    void pessoaJuridicaSemRgNemDataNascimentoDeveSerAceita() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fornecedorJson(cnpj(), null, null, "12345678")))
                .andExpect(status().isCreated());
    }

    @Test
    void buscarPorCpfComMascaraDeveEncontrarOFornecedor() throws Exception {
        String token = obterToken(mvc);
        String cpf = cpf();
        criarPessoaFisica(token, cpf);

        mvc.perform(get(BASE + "/buscar/cpfcnpj")
                        .param("cpfCnpj", mascararCpf(cpf))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cpfCnpj").value(cpf));
    }

    @Test
    void getInexistenteDeveRetornar404ComProblemDetail() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(get(BASE + "/999999999")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail", containsString("999999999")));
    }

    @Test
    void putInexistenteDeveRetornar404() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(put(BASE + "/999999999")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(atualizacaoJson("Novo Nome", "MG-1", "1990-05-10", "12345678")))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteInexistenteDeveRetornar404() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(delete(BASE + "/999999999")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void putValidoDeveAtualizarCamposSemAlterarCpf() throws Exception {
        String token = obterToken(mvc);
        String cpf = cpf();
        long id = criarPessoaFisica(token, cpf);

        mvc.perform(put(BASE + "/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(atualizacaoJson("Nome Atualizado", "MG-777", "1980-02-20", "87654321")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Nome Atualizado"))
                .andExpect(jsonPath("$.cep").value("87654321"))
                .andExpect(jsonPath("$.cpfCnpj").value(cpf));
    }

    @Test
    void deleteDeveRemoverFornecedor() throws Exception {
        String token = obterToken(mvc);
        long id = criarPessoaFisica(token, cpf());

        mvc.perform(delete(BASE + "/" + id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mvc.perform(get(BASE + "/" + id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void semTokenDeveRetornar401ComProblemDetail() throws Exception {
        mvc.perform(get(BASE))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.senha").doesNotExist());
    }

    private long criarPessoaFisica(String token, String cpf) throws Exception {
        String resposta = mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fornecedorJson(cpf, "MG-123", "1990-05-10", "12345678")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private static String fornecedorJson(String cpfCnpj, String rg, String dataNascimento, String cep) {
        return """
                {"nome": "Fornecedor Teste", "cpfCnpj": "%s", "rg": %s, "dataNascimento": %s,
                 "email": "contato@exemplo.com", "cep": "%s"}
                """.formatted(cpfCnpj, texto(rg), texto(dataNascimento), cep);
    }

    private static String atualizacaoJson(String nome, String rg, String dataNascimento, String cep) {
        return """
                {"nome": "%s", "rg": %s, "dataNascimento": %s,
                 "email": "contato@exemplo.com", "cep": "%s"}
                """.formatted(nome, texto(rg), texto(dataNascimento), cep);
    }

    private static String texto(String valor) {
        return valor == null ? "null" : "\"" + valor + "\"";
    }
}

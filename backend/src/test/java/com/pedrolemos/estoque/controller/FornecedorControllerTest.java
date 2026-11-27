package com.pedrolemos.estoque.controller;

import static com.pedrolemos.estoque.support.AuthTestSupport.obterToken;
import static com.pedrolemos.estoque.support.DocumentosTestData.cnpj;
import static com.pedrolemos.estoque.support.DocumentosTestData.cpf;
import static com.pedrolemos.estoque.support.DocumentosTestData.mascararCpf;
import static com.pedrolemos.estoque.support.DocumentosTestData.trocarUltimoDigito;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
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
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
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
    void filtroPorCpfComMascaraDeveEncontrarOFornecedor() throws Exception {
        String token = obterToken(mvc);
        String cpf = cpf();
        criarPessoaFisica(token, cpf);

        mvc.perform(get(BASE).param("cpfCnpj", mascararCpf(cpf))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.conteudo[0].cpfCnpj").value(cpf));
    }

    @Test
    void filtroPorPrefixoDeCpfDeveEncontrarOFornecedor() throws Exception {
        String token = obterToken(mvc);
        String cpf = cpf();
        criarPessoaFisica(token, cpf);

        mvc.perform(get(BASE).param("cpfCnpj", mascararCpf(cpf).substring(0, 7))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo[*].cpfCnpj", hasItems(cpf)));
    }

    @Test
    void filtroPorNomeParcialSemDiferenciarCaixaDeveEncontrarOFornecedor() throws Exception {
        String token = obterToken(mvc);
        String marca = "Filtro" + UUID.randomUUID().toString().substring(0, 8);
        criarPessoaFisica(token, cpf(), marca.toUpperCase());

        mvc.perform(get(BASE).param("nome", marca.toLowerCase().substring(0, 10))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.conteudo[0].nome").value(marca.toUpperCase()));
    }

    @Test
    void combinacaoDeNomeECpfDeveAplicarOsDoisFiltros() throws Exception {
        String token = obterToken(mvc);
        String marca = "Combo" + UUID.randomUUID().toString().substring(0, 8);
        String cpfAlvo = cpf();
        criarPessoaFisica(token, cpfAlvo, marca + " Alvo");
        criarPessoaFisica(token, cpf(), marca + " Outro");

        mvc.perform(get(BASE).param("nome", marca).param("cpfCnpj", mascararCpf(cpfAlvo))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.conteudo[0].cpfCnpj").value(cpfAlvo));
    }

    @Test
    void paginacaoDeveRespeitarPageESize() throws Exception {
        String token = obterToken(mvc);
        String marca = "Paginado" + UUID.randomUUID().toString().substring(0, 8);
        for (int i = 0; i < 3; i++) {
            criarPessoaFisica(token, cpf(), marca + " " + i);
        }

        mvc.perform(get(BASE).param("nome", marca).param("size", "2").param("page", "0")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo", hasSize(2)))
                .andExpect(jsonPath("$.pagina").value(0))
                .andExpect(jsonPath("$.tamanho").value(2))
                .andExpect(jsonPath("$.totalElementos").value(3))
                .andExpect(jsonPath("$.totalPaginas").value(2));

        mvc.perform(get(BASE).param("nome", marca).param("size", "2").param("page", "1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo", hasSize(1)));
    }

    @Test
    void sizeAcimaDoMaximoDeveSerLimitadoA100() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(get(BASE).param("size", "500")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tamanho").value(100));
    }

    @Test
    void ordenacaoPorCampoInexistenteDeveRetornar400() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(get(BASE).param("sort", "campoInexistente")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void endpointsDeBuscaAntigosNaoExistemMais() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(get(BASE + "/buscar/cpfcnpj").param("cpfCnpj", "12345678909")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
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
        return criarPessoaFisica(token, cpf, "Fornecedor Teste");
    }

    private long criarPessoaFisica(String token, String cpf, String nome) throws Exception {
        String resposta = mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fornecedorJson(nome, cpf, "MG-123", "1990-05-10", "12345678")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private static String fornecedorJson(String cpfCnpj, String rg, String dataNascimento, String cep) {
        return fornecedorJson("Fornecedor Teste", cpfCnpj, rg, dataNascimento, cep);
    }

    private static String fornecedorJson(String nome, String cpfCnpj, String rg, String dataNascimento, String cep) {
        return """
                {"nome": "%s", "cpfCnpj": "%s", "rg": %s, "dataNascimento": %s,
                 "email": "contato@exemplo.com", "cep": "%s"}
                """.formatted(nome, cpfCnpj, texto(rg), texto(dataNascimento), cep);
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

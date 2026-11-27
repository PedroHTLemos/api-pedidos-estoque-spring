package com.pedrolemos.estoque.controller;

import static com.pedrolemos.estoque.support.AuthTestSupport.obterToken;
import static com.pedrolemos.estoque.support.DocumentosTestData.cnpj;
import static com.pedrolemos.estoque.support.DocumentosTestData.cpf;
import static com.pedrolemos.estoque.support.DocumentosTestData.mascararCnpj;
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
import java.util.List;
import java.util.StringJoiner;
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
class EmpresaControllerTest {

    private static final String BASE = "/empresas";

    @Autowired
    private MockMvc mvc;

    @Test
    void criarComFornecedoresDeveRetornar201ComLocationECorpo() throws Exception {
        String token = obterToken(mvc);
        long f1 = criarFornecedor(token, cpf());
        long f2 = criarFornecedor(token, cpf());
        String cnpj = cnpj();

        mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empresaJson(mascararCnpj(cnpj), "Empresa Teste", "12345-678", f1, f2)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern(".*/empresas/\\d+")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.cnpj").value(cnpj))
                .andExpect(jsonPath("$.cep").value("12345678"))
                .andExpect(jsonPath("$.fornecedores", hasSize(2)))
                .andExpect(jsonPath("$.empresas").doesNotExist());
    }

    @Test
    void validacaoInvalidaDeveRetornar400ComErrosPorCampo() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empresaJson("", "", "abc", (Long[]) null)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.erros[*].campo", hasItems("cnpj", "nomeFantasia", "cep")));
    }

    @Test
    void cnpjComDigitoVerificadorErradoDeveRetornar400() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empresaJson(trocarUltimoDigito(cnpj()), "Empresa Teste", "12345678")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[*].campo", hasItems("cnpj")));
    }

    @Test
    void cnpjDuplicadoDeveRetornar409() throws Exception {
        String token = obterToken(mvc);
        String cnpj = cnpj();
        criarEmpresa(token, cnpj);

        mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empresaJson(mascararCnpj(cnpj), "Outra Empresa", "12345678")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void vinculoComFornecedorInexistenteDeveRetornar404ComOId() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empresaJson(cnpj(), "Empresa Teste", "12345678", 999999999L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail", containsString("999999999")));
    }

    @Test
    void getInexistenteDeveRetornar404() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(get(BASE + "/999999999")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void putInexistenteDeveRetornar404() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(put(BASE + "/999999999")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(atualizacaoJson("Nome", "12345678", List.of())))
                .andExpect(status().isNotFound());
    }

    @Test
    void putSemFornecedorIdsDeveRetornar400ComErroNoCampo() throws Exception {
        String token = obterToken(mvc);
        long id = criarEmpresa(token, cnpj());

        mvc.perform(put(BASE + "/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nomeFantasia": "Nome", "cep": "12345678"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[*].campo", hasItems("fornecedorIds")));
    }

    @Test
    void putComListaVaziaDeveRemoverTodosOsVinculos() throws Exception {
        String token = obterToken(mvc);
        long f1 = criarFornecedor(token, cpf());
        long id = criarEmpresa(token, cnpj(), f1);

        mvc.perform(put(BASE + "/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(atualizacaoJson("Empresa Teste", "12345678", List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fornecedores", hasSize(0)));
    }

    @Test
    void deleteInexistenteDeveRetornar404() throws Exception {
        String token = obterToken(mvc);

        mvc.perform(delete(BASE + "/999999999")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void putValidoDeveAtualizarNomeEVinculosSemAlterarCnpj() throws Exception {
        String token = obterToken(mvc);
        long f1 = criarFornecedor(token, cpf());
        long f2 = criarFornecedor(token, cpf());
        String cnpj = cnpj();
        long id = criarEmpresa(token, cnpj, f1);

        mvc.perform(put(BASE + "/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(atualizacaoJson("Nome Atualizado", "87654321", List.of(f2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeFantasia").value("Nome Atualizado"))
                .andExpect(jsonPath("$.cnpj").value(cnpj))
                .andExpect(jsonPath("$.fornecedores", hasSize(1)))
                .andExpect(jsonPath("$.fornecedores[0].id").value(f2));
    }

    @Test
    void listarFornecedoresDaEmpresaDeveRetornarOsVinculados() throws Exception {
        String token = obterToken(mvc);
        long f1 = criarFornecedor(token, cpf());
        long id = criarEmpresa(token, cnpj(), f1);

        mvc.perform(get(BASE + "/" + id + "/fornecedores")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(f1));
    }

    @Test
    void filtroPorNomeParcialSemDiferenciarCaixaDeveEncontrarAEmpresa() throws Exception {
        String token = obterToken(mvc);
        String marca = "Marca" + UUID.randomUUID().toString().substring(0, 8);
        criarEmpresa(token, cnpj(), marca.toUpperCase());

        mvc.perform(get(BASE).param("nome", marca.toLowerCase().substring(0, 9))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.conteudo[0].nomeFantasia").value(marca.toUpperCase()));
    }

    @Test
    void filtroPorCnpjComMascaraEPrefixoDeveEncontrarAEmpresa() throws Exception {
        String token = obterToken(mvc);
        String cnpj = cnpj();
        criarEmpresa(token, cnpj, "Empresa Prefixo");

        mvc.perform(get(BASE).param("cnpj", mascararCnpj(cnpj).substring(0, 10))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo[*].cnpj", hasItems(cnpj)));
    }

    @Test
    void combinacaoDeNomeECnpjDeveAplicarOsDoisFiltros() throws Exception {
        String token = obterToken(mvc);
        String marca = "Combo" + UUID.randomUUID().toString().substring(0, 8);
        String cnpjAlvo = cnpj();
        criarEmpresa(token, cnpjAlvo, marca + " Alvo");
        criarEmpresa(token, cnpj(), marca + " Outra");

        mvc.perform(get(BASE).param("nome", marca).param("cnpj", cnpjAlvo)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.conteudo[0].cnpj").value(cnpjAlvo));
    }

    @Test
    void paginacaoDeveRespeitarPageESize() throws Exception {
        String token = obterToken(mvc);
        String marca = "Paginada" + UUID.randomUUID().toString().substring(0, 8);
        for (int i = 0; i < 3; i++) {
            criarEmpresa(token, cnpj(), marca + " " + i);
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
    void deleteDeveRemoverEmpresa() throws Exception {
        String token = obterToken(mvc);
        long id = criarEmpresa(token, cnpj());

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
                .andExpect(jsonPath("$.status").value(401));
    }

    private long criarFornecedor(String token, String cpf) throws Exception {
        String resposta = mvc.perform(post("/fornecedores")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Fornecedor Teste", "cpfCnpj": "%s", "rg": "MG-123",
                                 "dataNascimento": "1990-05-10", "email": "contato@exemplo.com", "cep": "12345678"}
                                """.formatted(cpf)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private long criarEmpresa(String token, String cnpj, Long... fornecedorIds) throws Exception {
        return criarEmpresa(token, cnpj, "Empresa Teste", fornecedorIds);
    }

    private long criarEmpresa(String token, String cnpj, String nomeFantasia, Long... fornecedorIds) throws Exception {
        String resposta = mvc.perform(post(BASE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empresaJson(cnpj, nomeFantasia, "12345678", fornecedorIds)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private static String empresaJson(String cnpj, String nomeFantasia, String cep, Long... fornecedorIds) {
        return """
                {"cnpj": "%s", "nomeFantasia": "%s", "cep": "%s", "fornecedorIds": %s}
                """.formatted(cnpj, nomeFantasia, cep, idsJson(fornecedorIds));
    }

    private static String atualizacaoJson(String nomeFantasia, String cep, List<Long> fornecedorIds) {
        return """
                {"nomeFantasia": "%s", "cep": "%s", "fornecedorIds": %s}
                """.formatted(nomeFantasia, cep, idsJson(fornecedorIds.toArray(Long[]::new)));
    }

    private static String idsJson(Long... ids) {
        if (ids == null) {
            return "null";
        }
        StringJoiner sj = new StringJoiner(", ", "[", "]");
        for (Long id : ids) {
            if (id != null) {
                sj.add(id.toString());
            }
        }
        return sj.toString();
    }
}

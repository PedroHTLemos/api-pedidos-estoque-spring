package com.pedrolemos.estoque.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import com.pedrolemos.estoque.TestcontainersConfiguration;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de autenticação JWT com MockMvc.
 * @Transactional faz rollback ao fim de cada teste, então os usuários criados não ficam no banco.
 * Cada teste usa um e-mail único.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class AuthMockMvcTest {

    private static final String SENHA = "senha123";

    @Autowired
    private MockMvc mvc;

    @Test
    void registroDeveCriarUsuarioComStatus201() throws Exception {
        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson(emailUnico())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.senha").doesNotExist());
    }

    @Test
    void registroComEmailInvalidoDeveRetornar400() throws Exception {
        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson("nao-e-um-email")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginComSucessoDeveRetornarToken() throws Exception {
        String email = emailUnico();
        registrar(email);

        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, SENHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"));
    }

    @Test
    void loginComSenhaErradaDeveRetornar401() throws Exception {
        String email = emailUnico();
        registrar(email);

        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, "senha-errada")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginComUsuarioInexistenteDeveRetornar401() throws Exception {
        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(emailUnico(), SENHA)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void acessoAEmpresasSemTokenDeveRetornar401() throws Exception {
        mvc.perform(get("/empresas"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void acessoAEmpresasComTokenValidoDeveRetornar200() throws Exception {
        String email = emailUnico();
        registrar(email);

        String resposta = mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, SENHA)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String token = resposta.replaceAll(".*\"token\"\\s*:\\s*\"([^\"]+)\".*", "$1");

        mvc.perform(get("/empresas")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void acessoAEmpresasComTokenInvalidoDeveRetornar401() throws Exception {
        mvc.perform(get("/empresas")
                        .header("Authorization", "Bearer token.invalido.aqui"))
                .andExpect(status().isUnauthorized());
    }

    private void registrar(String email) throws Exception {
        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson(email)))
                .andExpect(status().isCreated());
    }

    private static String emailUnico() {
        return "teste-" + UUID.randomUUID() + "@exemplo.com";
    }

    private static String registroJson(String email) {
        return """
                {"nome": "Usuário Teste", "email": "%s", "senha": "%s"}
                """.formatted(email, SENHA);
    }

    private static String loginJson(String email, String senha) {
        return """
                {"email": "%s", "senha": "%s"}
                """.formatted(email, senha);
    }
}

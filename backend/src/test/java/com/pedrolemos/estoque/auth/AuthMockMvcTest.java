package com.pedrolemos.estoque.auth;

import static com.pedrolemos.estoque.support.AuthTestSupport.SENHA;
import static com.pedrolemos.estoque.support.AuthTestSupport.emailUnico;
import static com.pedrolemos.estoque.support.AuthTestSupport.loginJson;
import static com.pedrolemos.estoque.support.AuthTestSupport.obterToken;
import static com.pedrolemos.estoque.support.AuthTestSupport.registrar;
import static com.pedrolemos.estoque.support.AuthTestSupport.registroJson;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pedrolemos.estoque.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Transactional
class AuthMockMvcTest {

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
    void registroComEmailJaCadastradoDeveRetornar409ComProblemDetail() throws Exception {
        String email = emailUnico();
        registrar(mvc, email);

        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson(email)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("E-mail já cadastrado"));
    }

    @Test
    void loginComSucessoDeveRetornarToken() throws Exception {
        String email = emailUnico();
        registrar(mvc, email);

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
        registrar(mvc, email);

        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, "senha-errada")))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void loginComUsuarioInexistenteDeveRetornar401() throws Exception {
        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(emailUnico(), SENHA)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void acessoAEmpresasSemTokenDeveRetornar401ComProblemDetail() throws Exception {
        mvc.perform(get("/empresas"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void acessoAEmpresasComTokenValidoDeveRetornar200() throws Exception {
        String token = obterToken(mvc);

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
}

package com.pedrolemos.estoque.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

public final class AuthTestSupport {

    public static final String SENHA = "senha123";

    private AuthTestSupport() {}

    public static String emailUnico() {
        return "teste-" + UUID.randomUUID() + "@exemplo.com";
    }

    public static void registrar(MockMvc mvc, String email) throws Exception {
        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson(email)))
                .andExpect(status().isCreated());
    }

    public static String obterToken(MockMvc mvc) throws Exception {
        String email = emailUnico();
        registrar(mvc, email);

        String resposta = mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, SENHA)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return JsonPath.read(resposta, "$.token");
    }

    public static String registroJson(String email) {
        return """
                {"nome": "Usuário Teste", "email": "%s", "senha": "%s"}
                """.formatted(email, SENHA);
    }

    public static String loginJson(String email, String senha) {
        return """
                {"email": "%s", "senha": "%s"}
                """.formatted(email, senha);
    }
}

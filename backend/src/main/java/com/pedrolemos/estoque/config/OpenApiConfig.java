package com.pedrolemos.estoque.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;
import org.springframework.web.method.HandlerMethod;
import java.util.Map;

@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA_SEGURANCA = "bearerAuth";
    private static final String ESQUEMA_ERRO = "ProblemDetail";

    private static final Map<String, String> RESPOSTAS_DE_ERRO = Map.of(
            "400", "Requisição inválida ou campos inválidos",
            "401", "Não autenticado (token ausente, inválido ou credenciais incorretas)",
            "404", "Recurso não encontrado",
            "409", "Conflito com dados existentes",
            "422", "Regra de negócio violada",
            "503", "Serviço externo (consulta de CEP) indisponível");

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API de pedidos e estoque")
                        .version("0.0.1-SNAPSHOT")
                        .description("API REST para cadastro de empresas e fornecedores e do vínculo entre eles. "
                                + "Erros seguem o formato RFC 9457 (ProblemDetail). "
                                + "Use o endpoint /auth/login e informe o token no botão Authorize."))
                .components(new Components()
                        .addSecuritySchemes(ESQUEMA_SEGURANCA, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT"))
                        .addSchemas(ESQUEMA_ERRO, esquemaProblemDetail()))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_SEGURANCA));
    }

    @Bean
    public OperationCustomizer respostasDeErroPadrao() {
        return (Operation operation, HandlerMethod handlerMethod) -> {
            if (operation.getResponses() == null) {
                operation.setResponses(new ApiResponses());
            }
            RESPOSTAS_DE_ERRO.forEach((codigo, descricao) -> {
                if (!operation.getResponses().containsKey(codigo)) {
                    operation.getResponses().addApiResponse(codigo, new ApiResponse()
                            .description(descricao)
                            .content(new Content().addMediaType(APPLICATION_PROBLEM_JSON_VALUE,
                                    new MediaType().schema(new Schema<>().$ref(ESQUEMA_ERRO)))));
                }
            });
            return operation;
        };
    }

    private static Schema<?> esquemaProblemDetail() {
        return new ObjectSchema()
                .description("Erro no formato RFC 9457 (application/problem+json)")
                .addProperty("type", new StringSchema().example("about:blank"))
                .addProperty("title", new StringSchema().example("Recurso não encontrado"))
                .addProperty("status", new IntegerSchema().example(404))
                .addProperty("detail", new StringSchema().example("Fornecedor não encontrado: 1"))
                .addProperty("instance", new StringSchema().example("/fornecedores/1"))
                .addProperty("erros", new ArraySchema().items(new ObjectSchema()
                        .addProperty("campo", new StringSchema().example("cpfCnpj"))
                        .addProperty("mensagem", new StringSchema().example("CPF ou CNPJ inválido"))));
    }
}

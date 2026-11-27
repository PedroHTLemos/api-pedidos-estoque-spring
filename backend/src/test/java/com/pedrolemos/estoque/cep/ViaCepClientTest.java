package com.pedrolemos.estoque.cep;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.pedrolemos.estoque.exception.CepNaoEncontradoException;
import com.pedrolemos.estoque.exception.ServicoCepIndisponivelException;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ViaCepClientTest {

    private static final String BASE = "https://viacep.test/ws";

    private final RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
    private final MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
    private final ViaCepClient cliente = new ViaCepClient(builder.build());

    @Test
    void cepValidoDeveDevolverUfECidade() {
        servidor.expect(requestTo(BASE + "/80010000/json/"))
                .andRespond(withSuccess("""
                        {"cep": "80010-000", "logradouro": "Praça Tiradentes", "localidade": "Curitiba",
                         "uf": "PR", "ibge": "4106902"}
                        """, MediaType.APPLICATION_JSON));

        Endereco endereco = cliente.consultar("80010000");

        assertThat(endereco).isEqualTo(new Endereco("80010000", "PR", "Curitiba"));
        servidor.verify();
    }

    @Test
    void respostaComErroTrueDeveSerCepNaoEncontrado() {
        servidor.expect(requestTo(BASE + "/99999999/json/"))
                .andRespond(withSuccess("{\"erro\": true}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> cliente.consultar("99999999"))
                .isInstanceOf(CepNaoEncontradoException.class)
                .hasMessage("CEP não encontrado: 99999999");
    }

    @Test
    void respostaBadRequestDeveSerCepNaoEncontrado() {
        servidor.expect(requestTo(BASE + "/1234/json/"))
                .andRespond(withBadRequest());

        assertThatThrownBy(() -> cliente.consultar("1234"))
                .isInstanceOf(CepNaoEncontradoException.class);
    }

    @Test
    void erro5xxDeveSerServicoIndisponivel() {
        servidor.expect(requestTo(BASE + "/30130100/json/"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> cliente.consultar("30130100"))
                .isInstanceOf(ServicoCepIndisponivelException.class);
    }

    @Test
    void falhaDeIoDeveSerServicoIndisponivel() {
        servidor.expect(requestTo(BASE + "/30130100/json/"))
                .andRespond(withException(new IOException("conexão recusada")));

        assertThatThrownBy(() -> cliente.consultar("30130100"))
                .isInstanceOf(ServicoCepIndisponivelException.class);
    }
}

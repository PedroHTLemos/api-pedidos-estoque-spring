package com.pedrolemos.estoque.cep;

import com.pedrolemos.estoque.exception.CepNaoEncontradoException;
import com.pedrolemos.estoque.exception.ServicoCepIndisponivelException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@Component
public class ViaCepClient implements ConsultaCep {

    private final RestClient restClient;

    public ViaCepClient(RestClient viaCepRestClient) {
        this.restClient = viaCepRestClient;
    }

    @Override
    public Endereco consultar(String cep) {
        ViaCepResposta resposta;
        try {
            resposta = restClient.get()
                    .uri("/{cep}/json/", cep)
                    .retrieve()
                    .body(ViaCepResposta.class);
        } catch (HttpClientErrorException e) {
            int status = e.getStatusCode().value();
            if (status == 400 || status == 404) {
                throw new CepNaoEncontradoException(cep);
            }
            throw new ServicoCepIndisponivelException(e);
        } catch (HttpServerErrorException e) {
            throw new ServicoCepIndisponivelException(e);
        } catch (ResourceAccessException e) {
            throw new ServicoCepIndisponivelException(e);
        }

        if (resposta == null || Boolean.TRUE.equals(resposta.erro())) {
            throw new CepNaoEncontradoException(cep);
        }
        return new Endereco(cep, resposta.uf(), resposta.localidade());
    }

    private record ViaCepResposta(String uf, String localidade, Boolean erro) {}
}

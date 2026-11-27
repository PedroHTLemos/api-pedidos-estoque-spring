package com.pedrolemos.estoque.support;

import com.pedrolemos.estoque.cep.ConsultaCep;
import com.pedrolemos.estoque.cep.Endereco;
import com.pedrolemos.estoque.exception.CepNaoEncontradoException;
import com.pedrolemos.estoque.exception.ServicoCepIndisponivelException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration(proxyBeanMethods = false)
public class TestBeansConfiguration {

    @Bean
    @Primary
    ConsultaCep consultaCepStub() {
        return cep -> switch (cep) {
            case "80010000" -> new Endereco(cep, "PR", "Curitiba");
            case "30130100" -> new Endereco(cep, "MG", "Belo Horizonte");
            case "99999999" -> throw new CepNaoEncontradoException(cep);
            case "11111111" -> throw new ServicoCepIndisponivelException(new RuntimeException("indisponível"));
            default -> new Endereco(cep, "SP", "São Paulo");
        };
    }

    @Bean
    @Primary
    Clock clockFixo() {
        return Clock.fixed(Instant.parse("2026-06-15T15:00:00Z"), ZoneId.of("America/Sao_Paulo"));
    }
}

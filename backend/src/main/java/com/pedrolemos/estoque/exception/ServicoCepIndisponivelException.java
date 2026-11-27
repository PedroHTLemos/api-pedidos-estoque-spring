package com.pedrolemos.estoque.exception;

public class ServicoCepIndisponivelException extends RuntimeException {

    public ServicoCepIndisponivelException(Throwable causa) {
        super("Serviço de consulta de CEP indisponível.", causa);
    }
}

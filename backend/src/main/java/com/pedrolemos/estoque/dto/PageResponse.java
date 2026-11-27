package com.pedrolemos.estoque.dto;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

public record PageResponse<T>(
        List<T> conteudo,
        int pagina,
        int tamanho,
        long totalElementos,
        int totalPaginas
) {

    public static <E, T> PageResponse<T> de(Page<E> pagina, Function<E, T> mapeamento) {
        return new PageResponse<>(
                pagina.getContent().stream().map(mapeamento).toList(),
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages());
    }
}

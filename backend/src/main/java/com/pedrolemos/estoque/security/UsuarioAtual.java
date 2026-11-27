package com.pedrolemos.estoque.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class UsuarioAtual {

    public String email() {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null) {
            throw new IllegalStateException("Nenhum usuário autenticado no contexto da requisição.");
        }
        return autenticacao.getName();
    }
}

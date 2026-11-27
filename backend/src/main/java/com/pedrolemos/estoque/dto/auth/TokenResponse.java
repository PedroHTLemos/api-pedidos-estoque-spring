package com.pedrolemos.estoque.dto.auth;

public record TokenResponse(String token, String tipo, long expiresIn) {}

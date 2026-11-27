package com.pedrolemos.estoque.dto;

public record TokenResponse(String token, String tipo, long expiresIn) {}

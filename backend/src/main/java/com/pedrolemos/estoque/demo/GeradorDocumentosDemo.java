package com.pedrolemos.estoque.demo;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

final class GeradorDocumentosDemo {

    private static final int[] PESOS_CPF_1 = {10, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_CPF_2 = {11, 10, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_CNPJ_1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_CNPJ_2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private final Random random;
    private final Set<String> emitidos = new HashSet<>();

    GeradorDocumentosDemo(long semente) {
        this.random = new Random(semente);
    }

    String cpf() {
        while (true) {
            String base = digitos(9);
            String documento = base + digitoVerificador(base, PESOS_CPF_1);
            documento += digitoVerificador(documento, PESOS_CPF_2);
            if (!todosIguais(documento) && emitidos.add(documento)) {
                return documento;
            }
        }
    }

    String cnpj() {
        while (true) {
            String base = digitos(8) + "0001";
            String documento = base + digitoVerificador(base, PESOS_CNPJ_1);
            documento += digitoVerificador(documento, PESOS_CNPJ_2);
            if (emitidos.add(documento)) {
                return documento;
            }
        }
    }

    private String digitos(int quantidade) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < quantidade; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    private static int digitoVerificador(String digitos, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += (digitos.charAt(i) - '0') * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private static boolean todosIguais(String digitos) {
        return digitos.chars().distinct().count() == 1;
    }
}

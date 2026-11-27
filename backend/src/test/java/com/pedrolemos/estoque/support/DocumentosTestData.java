package com.pedrolemos.estoque.support;

import java.util.concurrent.ThreadLocalRandom;

public final class DocumentosTestData {

    private static final int[] PESOS_CPF_1 = {10, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_CPF_2 = {11, 10, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_CNPJ_1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_CNPJ_2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private DocumentosTestData() {}

    public static String cpf() {
        String base = digitosAleatorios(9);
        String comPrimeiro = base + dv(base, PESOS_CPF_1);
        return comPrimeiro + dv(comPrimeiro, PESOS_CPF_2);
    }

    public static String cnpj() {
        String base = digitosAleatorios(8) + "0001";
        String comPrimeiro = base + dv(base, PESOS_CNPJ_1);
        return comPrimeiro + dv(comPrimeiro, PESOS_CNPJ_2);
    }

    public static String mascararCpf(String digitos) {
        return digitos.replaceFirst("(\\d{3})(\\d{3})(\\d{3})(\\d{2})", "$1.$2.$3-$4");
    }

    public static String mascararCnpj(String digitos) {
        return digitos.replaceFirst("(\\d{2})(\\d{3})(\\d{3})(\\d{4})(\\d{2})", "$1.$2.$3/$4-$5");
    }

    public static String trocarUltimoDigito(String digitos) {
        int ultimo = digitos.charAt(digitos.length() - 1) - '0';
        return digitos.substring(0, digitos.length() - 1) + ((ultimo + 1) % 10);
    }

    private static int dv(String digitos, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += (digitos.charAt(i) - '0') * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private static String digitosAleatorios(int tamanho) {
        while (true) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < tamanho; i++) {
                sb.append(ThreadLocalRandom.current().nextInt(10));
            }
            String s = sb.toString();
            if (s.chars().distinct().count() > 1) {
                return s;
            }
        }
    }
}

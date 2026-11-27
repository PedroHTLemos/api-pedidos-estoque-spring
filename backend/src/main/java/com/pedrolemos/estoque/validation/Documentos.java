package com.pedrolemos.estoque.validation;

public final class Documentos {

    private static final int[] PESOS_CPF_1 = {10, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_CPF_2 = {11, 10, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_CNPJ_1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_CNPJ_2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private Documentos() {}

    public static String somenteDigitos(String valor) {
        return valor == null ? null : valor.replaceAll("\\D", "");
    }

    public static boolean ehCpf(String digitos) {
        return digitos != null && digitos.length() == 11;
    }

    public static boolean ehCnpj(String digitos) {
        return digitos != null && digitos.length() == 14;
    }

    public static boolean cpfValido(String digitos) {
        return ehCpf(digitos)
                && !todosIguais(digitos)
                && digitoVerificador(digitos, PESOS_CPF_1, 9) == digitos.charAt(9) - '0'
                && digitoVerificador(digitos, PESOS_CPF_2, 10) == digitos.charAt(10) - '0';
    }

    public static boolean cnpjValido(String digitos) {
        return ehCnpj(digitos)
                && !todosIguais(digitos)
                && digitoVerificador(digitos, PESOS_CNPJ_1, 12) == digitos.charAt(12) - '0'
                && digitoVerificador(digitos, PESOS_CNPJ_2, 13) == digitos.charAt(13) - '0';
    }

    private static int digitoVerificador(String digitos, int[] pesos, int tamanho) {
        int soma = 0;
        for (int i = 0; i < tamanho; i++) {
            soma += (digitos.charAt(i) - '0') * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private static boolean todosIguais(String digitos) {
        return digitos.chars().distinct().count() == 1;
    }
}

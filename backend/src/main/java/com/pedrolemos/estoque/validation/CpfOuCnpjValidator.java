package com.pedrolemos.estoque.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CpfOuCnpjValidator implements ConstraintValidator<CpfOuCnpj, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext context) {
        if (valor == null) {
            return true;
        }
        if (!valor.matches("[\\d.\\-/ ]+")) {
            return false;
        }
        String digitos = Documentos.somenteDigitos(valor);
        return Documentos.cpfValido(digitos) || Documentos.cnpjValido(digitos);
    }
}

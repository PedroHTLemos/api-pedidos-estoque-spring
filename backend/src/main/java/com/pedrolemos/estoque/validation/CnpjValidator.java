package com.pedrolemos.estoque.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CnpjValidator implements ConstraintValidator<Cnpj, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext context) {
        if (valor == null) {
            return true;
        }
        if (!valor.matches("[\\d.\\-/ ]+")) {
            return false;
        }
        return Documentos.cnpjValido(Documentos.somenteDigitos(valor));
    }
}

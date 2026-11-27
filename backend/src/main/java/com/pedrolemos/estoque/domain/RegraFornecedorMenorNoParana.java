package com.pedrolemos.estoque.domain;

import com.pedrolemos.estoque.exception.RegraNegocioException;
import com.pedrolemos.estoque.model.Empresa;
import com.pedrolemos.estoque.model.Fornecedor;
import com.pedrolemos.estoque.validation.Documentos;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class RegraFornecedorMenorNoParana {

    static final String UF_PARANA = "PR";
    static final int IDADE_MINIMA = 18;

    private final Clock clock;

    public RegraFornecedorMenorNoParana(Clock clock) {
        this.clock = clock;
    }

    public void validarVinculos(String ufEmpresa, Collection<Fornecedor> fornecedores) {
        if (!UF_PARANA.equals(ufEmpresa)) {
            return;
        }
        List<String> nomes = fornecedores.stream()
                .filter(this::menorDeIdadePessoaFisica)
                .map(Fornecedor::getNome)
                .sorted()
                .toList();
        if (!nomes.isEmpty()) {
            throw new RegraNegocioException(
                    "Empresa do Paraná não pode ter fornecedor pessoa física menor de "
                            + IDADE_MINIMA + " anos: " + String.join(", ", nomes) + ".");
        }
    }

    public void validarFornecedor(Fornecedor fornecedor, Collection<Empresa> empresasVinculadas) {
        if (!menorDeIdadePessoaFisica(fornecedor)) {
            return;
        }
        boolean vinculadoAoParana = empresasVinculadas.stream()
                .anyMatch(e -> UF_PARANA.equals(e.getUf()));
        if (vinculadoAoParana) {
            throw new RegraNegocioException(
                    "Fornecedor pessoa física menor de " + IDADE_MINIMA
                            + " anos não pode estar vinculado a empresa do Paraná: "
                            + fornecedor.getNome() + ".");
        }
    }

    private boolean menorDeIdadePessoaFisica(Fornecedor fornecedor) {
        return Documentos.ehCpf(fornecedor.getCpfCnpj())
                && fornecedor.getDataNascimento() != null
                && Period.between(fornecedor.getDataNascimento(), LocalDate.now(clock)).getYears() < IDADE_MINIMA;
    }
}

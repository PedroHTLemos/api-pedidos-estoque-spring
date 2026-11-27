package com.pedrolemos.estoque.domain;

import static com.pedrolemos.estoque.support.DocumentosTestData.cnpj;
import static com.pedrolemos.estoque.support.DocumentosTestData.cpf;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pedrolemos.estoque.exception.RegraNegocioException;
import com.pedrolemos.estoque.model.Empresa;
import com.pedrolemos.estoque.model.Fornecedor;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

class RegraFornecedorMenorNoParanaTest {

    private static final Clock HOJE = Clock.fixed(
            Instant.parse("2026-06-15T15:00:00Z"), ZoneId.of("America/Sao_Paulo"));

    private final RegraFornecedorMenorNoParana regra = new RegraFornecedorMenorNoParana(HOJE);

    @Test
    void pessoaQueCompleta18AnosHojeDeveSerPermitida() {
        Fornecedor f = pessoaFisica("Completa Hoje", LocalDate.of(2008, 6, 15));

        assertThatCode(() -> regra.validarVinculos("PR", List.of(f))).doesNotThrowAnyException();
    }

    @Test
    void pessoaQueCompleta18AnosAmanhaDeveSerBloqueadaNoParana() {
        Fornecedor f = pessoaFisica("Completa Amanha", LocalDate.of(2008, 6, 16));

        assertThatThrownBy(() -> regra.validarVinculos("PR", List.of(f)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Completa Amanha");
    }

    @Test
    void pessoaJuridicaDeveSerIgnorada() {
        Fornecedor pj = new Fornecedor();
        pj.setNome("Empresa Fornecedora");
        pj.setCpfCnpj(cnpj());
        pj.setDataNascimento(LocalDate.of(2020, 1, 1));

        assertThatCode(() -> regra.validarVinculos("PR", List.of(pj))).doesNotThrowAnyException();
    }

    @Test
    void empresaForaDoParanaDeveIgnorarMenorDeIdade() {
        Fornecedor menor = pessoaFisica("Menor Mineiro", LocalDate.of(2012, 3, 10));

        assertThatCode(() -> regra.validarVinculos("MG", List.of(menor))).doesNotThrowAnyException();
    }

    @Test
    void pessoaJuridicaSemDataDeNascimentoNaoDeveGerarErro() {
        Fornecedor pj = new Fornecedor();
        pj.setNome("PJ Sem Data");
        pj.setCpfCnpj(cnpj());

        assertThatCode(() -> regra.validarVinculos("PR", List.of(pj))).doesNotThrowAnyException();
    }

    @Test
    void fornecedorMenorVinculadoAEmpresaParanaenseDeveSerBloqueadoNaAlteracao() {
        Fornecedor menor = pessoaFisica("Vinculado PR", LocalDate.of(2015, 1, 1));
        Empresa paranaense = new Empresa();
        paranaense.setUf("PR");
        menor.getEmpresas().add(paranaense);

        assertThatThrownBy(() -> regra.validarFornecedor(menor, menor.getEmpresas()))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Vinculado PR");
    }

    @Test
    void fornecedorMenorSemVinculoParanaenseDeveSerPermitidoNaAlteracao() {
        Fornecedor menor = pessoaFisica("Sem Vinculo PR", LocalDate.of(2015, 1, 1));
        Empresa mineira = new Empresa();
        mineira.setUf("MG");
        menor.getEmpresas().add(mineira);

        assertThatCode(() -> regra.validarFornecedor(menor, menor.getEmpresas())).doesNotThrowAnyException();
    }

    private static Fornecedor pessoaFisica(String nome, LocalDate nascimento) {
        Fornecedor f = new Fornecedor();
        f.setNome(nome);
        f.setCpfCnpj(cpf());
        f.setRg("MG-1");
        f.setDataNascimento(nascimento);
        return f;
    }
}

package com.pedrolemos.estoque.service;

import static com.pedrolemos.estoque.support.DocumentosTestData.cnpj;
import static com.pedrolemos.estoque.support.DocumentosTestData.cpf;
import static org.assertj.core.api.Assertions.assertThat;

import com.pedrolemos.estoque.TestcontainersConfiguration;
import com.pedrolemos.estoque.dto.PageResponse;
import com.pedrolemos.estoque.dto.empresa.EmpresaResponse;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorResponse;
import com.pedrolemos.estoque.model.Empresa;
import com.pedrolemos.estoque.model.Fornecedor;
import com.pedrolemos.estoque.repository.EmpresaRepository;
import com.pedrolemos.estoque.repository.FornecedorRepository;
import jakarta.persistence.EntityManagerFactory;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.annotation.DirtiesContext;

@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Import(TestcontainersConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ListagemSemNPlusOneTest {

    private static final int FORNECEDORES = 10;
    private static final int EMPRESAS = 3;
    private static final int LIMITE_DE_QUERIES = 3;

    @Autowired
    private FornecedorService fornecedorService;

    @Autowired
    private EmpresaService empresaService;

    @Autowired
    private FornecedorRepository fornecedorRepository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private final String lote = "Lote" + UUID.randomUUID().toString().substring(0, 8);
    private final List<Long> fornecedorIds = new ArrayList<>();
    private final List<Long> empresaIds = new ArrayList<>();

    @BeforeEach
    void criarDados() {
        for (int i = 0; i < FORNECEDORES; i++) {
            Fornecedor f = new Fornecedor();
            f.setNome(lote + " fornecedor " + i);
            f.setCpfCnpj(cpf());
            f.setRg("MG-" + i);
            f.setDataNascimento(LocalDate.of(1990, 1, 1));
            f.setEmail("contato@exemplo.com");
            f.setCep("12345678");
            fornecedorIds.add(fornecedorRepository.save(f).getId());
        }

        for (int j = 0; j < EMPRESAS; j++) {
            Empresa e = new Empresa();
            e.setCnpj(cnpj());
            e.setNomeFantasia(lote + " empresa " + j);
            e.setCep("12345678");
            e.setFornecedores(new HashSet<>(fornecedorRepository.findAllById(fornecedorIds)));
            empresaIds.add(empresaRepository.save(e).getId());
        }
    }

    @AfterEach
    void limparDados() {
        empresaRepository.deleteAllById(empresaIds);
        fornecedorRepository.deleteAllById(fornecedorIds);
    }

    @Test
    void consultasDeFornecedoresNaoCrescemComONumeroDeItens() {
        Statistics stats = statistics();
        Sort porNome = Sort.by("nome");

        stats.clear();
        PageResponse<FornecedorResponse> pequena =
                fornecedorService.listar(lote, null, PageRequest.of(0, 3, porNome));
        long consultasPequena = stats.getPrepareStatementCount();

        stats.clear();
        PageResponse<FornecedorResponse> grande =
                fornecedorService.listar(lote, null, PageRequest.of(0, FORNECEDORES, porNome));
        long consultasGrande = stats.getPrepareStatementCount();

        assertThat(pequena.conteudo()).hasSize(3);
        assertThat(grande.conteudo()).hasSize(FORNECEDORES);
        assertThat(grande.conteudo()).allSatisfy(f -> assertThat(f.empresas()).hasSize(EMPRESAS));
        assertThat(consultasGrande).isEqualTo(consultasPequena);
        assertThat(consultasGrande).isLessThanOrEqualTo(LIMITE_DE_QUERIES);
    }

    @Test
    void consultasDeEmpresasNaoCrescemComONumeroDeItens() {
        Statistics stats = statistics();
        Sort porNome = Sort.by("nomeFantasia");

        stats.clear();
        PageResponse<EmpresaResponse> pequena =
                empresaService.listar(lote, null, PageRequest.of(0, 1, porNome));
        long consultasPequena = stats.getPrepareStatementCount();

        stats.clear();
        PageResponse<EmpresaResponse> grande =
                empresaService.listar(lote, null, PageRequest.of(0, EMPRESAS, porNome));
        long consultasGrande = stats.getPrepareStatementCount();

        assertThat(pequena.conteudo()).hasSize(1);
        assertThat(grande.conteudo()).hasSize(EMPRESAS);
        assertThat(grande.conteudo()).allSatisfy(e -> assertThat(e.fornecedores()).hasSize(FORNECEDORES));
        assertThat(consultasGrande).isEqualTo(consultasPequena);
        assertThat(consultasGrande).isLessThanOrEqualTo(LIMITE_DE_QUERIES);
    }

    private Statistics statistics() {
        return entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    }
}

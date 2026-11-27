package com.pedrolemos.estoque.demo;

import static org.assertj.core.api.Assertions.assertThat;

import com.pedrolemos.estoque.domain.RegraFornecedorMenorNoParana;
import com.pedrolemos.estoque.model.Empresa;
import com.pedrolemos.estoque.model.Fornecedor;
import com.pedrolemos.estoque.model.StatusPedido;
import com.pedrolemos.estoque.repository.EmpresaRepository;
import com.pedrolemos.estoque.repository.FornecedorRepository;
import com.pedrolemos.estoque.repository.MovimentacaoEstoqueRepository;
import com.pedrolemos.estoque.repository.PedidoRepository;
import com.pedrolemos.estoque.repository.ProdutoRepository;
import com.pedrolemos.estoque.repository.UsuarioRepository;
import com.pedrolemos.estoque.support.TestBeansConfiguration;
import com.pedrolemos.estoque.validation.Documentos;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("demo")
@Import({DemoTestcontainersConfiguration.class, TestBeansConfiguration.class})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Transactional
class DadosDemoSeederIntegracaoTest {

    @Autowired
    private DadosDemoSeeder seeder;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private FornecedorRepository fornecedorRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private MovimentacaoEstoqueRepository movimentacaoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private RegraFornecedorMenorNoParana regraParana;

    @Autowired
    private Clock clock;

    @Test
    void criaOsTotaisEsperadosEOsUsuariosDeDemonstracao() {
        assertThat(empresaRepository.count()).isEqualTo(6);
        assertThat(fornecedorRepository.count()).isEqualTo(12);
        assertThat(produtoRepository.count()).isEqualTo(30);
        assertThat(produtoRepository.countByAtivoTrue()).isEqualTo(28);
        assertThat(pedidoRepository.count()).isEqualTo(15);
        assertThat(pedidoRepository.findAll().stream().filter(p -> p.getStatus() == StatusPedido.CANCELADO).count())
                .isEqualTo(2);
        assertThat(usuarioRepository.existsByEmail(DadosDemoSeeder.EMAIL_DEMO)).isTrue();
        assertThat(usuarioRepository.existsByEmail(DadosDemoSeeder.EMAIL_GESTOR)).isTrue();

        assertThat(empresaRepository.findAll()).allSatisfy(e ->
                assertThat(e.getFornecedores()).hasSizeBetween(3, 6));
        assertThat(empresaRepository.findAll()).allSatisfy(e ->
                assertThat(Documentos.cnpjValido(e.getCnpj())).isTrue());
        assertThat(fornecedorRepository.findAll()).allSatisfy(f ->
                assertThat(Documentos.cpfValido(f.getCpfCnpj()) || Documentos.cnpjValido(f.getCpfCnpj())).isTrue());
    }

    @Test
    void segundaExecucaoNaoDuplicaNada() throws Exception {
        long empresas = empresaRepository.count();
        long fornecedores = fornecedorRepository.count();
        long produtos = produtoRepository.count();
        long pedidos = pedidoRepository.count();
        long movimentacoes = movimentacaoRepository.count();

        seeder.run(new DefaultApplicationArguments());

        assertThat(empresaRepository.count()).isEqualTo(empresas);
        assertThat(fornecedorRepository.count()).isEqualTo(fornecedores);
        assertThat(produtoRepository.count()).isEqualTo(produtos);
        assertThat(pedidoRepository.count()).isEqualTo(pedidos);
        assertThat(movimentacaoRepository.count()).isEqualTo(movimentacoes);
    }

    @Test
    void nenhumEstoqueFicaNegativo() {
        assertThat(produtoRepository.findAll()).allSatisfy(p -> assertThat(p.getEstoque()).isGreaterThanOrEqualTo(0));
        assertThat(movimentacaoRepository.findAll()).allSatisfy(m -> assertThat(m.getSaldoApos()).isGreaterThanOrEqualTo(0));
    }

    @Test
    void regraDoParanaFoiRespeitada() {
        List<Empresa> empresas = empresaRepository.findAll();
        for (Empresa empresa : empresas) {
            regraParana.validarVinculos(empresa.getUf(), empresa.getFornecedores());
        }

        Fornecedor menor = fornecedorRepository.findAll().stream()
                .filter(f -> "Lucas Henrique Moura".equals(f.getNome()))
                .findFirst().orElseThrow();
        assertThat(Period.between(menor.getDataNascimento(), LocalDate.now(clock)).getYears()).isLessThan(18);
        assertThat(empresas.stream()
                .filter(e -> e.getFornecedores().contains(menor))
                .map(Empresa::getUf))
                .isNotEmpty()
                .doesNotContain("PR");
    }
}

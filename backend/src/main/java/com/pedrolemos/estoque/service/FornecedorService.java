package com.pedrolemos.estoque.service;

import com.pedrolemos.estoque.cep.ConsultaCep;
import com.pedrolemos.estoque.domain.RegraFornecedorMenorNoParana;
import com.pedrolemos.estoque.dto.PageResponse;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorRequest;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorResponse;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorUpdateRequest;
import com.pedrolemos.estoque.exception.ConflitoException;
import com.pedrolemos.estoque.exception.RecursoNaoEncontradoException;
import com.pedrolemos.estoque.exception.RegraNegocioException;
import com.pedrolemos.estoque.mapper.FornecedorMapper;
import com.pedrolemos.estoque.model.Fornecedor;
import com.pedrolemos.estoque.repository.EmpresaRepository;
import com.pedrolemos.estoque.repository.FornecedorRepository;
import com.pedrolemos.estoque.repository.ProdutoRepository;
import com.pedrolemos.estoque.repository.FornecedorSpecifications;
import com.pedrolemos.estoque.validation.Documentos;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class FornecedorService {

    private final FornecedorRepository fornecedorRepository;
    private final EmpresaRepository empresaRepository;
    private final ProdutoRepository produtoRepository;
    private final ConsultaCep consultaCep;
    private final RegraFornecedorMenorNoParana regraParana;
    private final TransactionTemplate transacao;

    public FornecedorService(FornecedorRepository fornecedorRepository,
                             EmpresaRepository empresaRepository,
                             ProdutoRepository produtoRepository,
                             ConsultaCep consultaCep,
                             RegraFornecedorMenorNoParana regraParana,
                             PlatformTransactionManager transactionManager) {
        this.fornecedorRepository = fornecedorRepository;
        this.empresaRepository = empresaRepository;
        this.produtoRepository = produtoRepository;
        this.consultaCep = consultaCep;
        this.regraParana = regraParana;
        this.transacao = new TransactionTemplate(transactionManager);
    }

    @Transactional(readOnly = true)
    public PageResponse<FornecedorResponse> listar(String nome, String cpfCnpj, Pageable pageable) {
        return PageResponse.de(
                fornecedorRepository.findAll(FornecedorSpecifications.filtrar(nome, cpfCnpj), pageable),
                FornecedorMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public FornecedorResponse buscarPorId(Long id) {
        return FornecedorMapper.toResponse(buscarEntidade(id));
    }

    public FornecedorResponse criar(FornecedorRequest request) {
        consultaCep.consultar(Documentos.somenteDigitos(request.cep()));
        return transacao.execute(status -> {
            Fornecedor fornecedor = FornecedorMapper.toEntity(request);
            validarPessoaFisica(fornecedor);
            if (fornecedorRepository.existsByCpfCnpj(fornecedor.getCpfCnpj())) {
                throw new ConflitoException("Já existe um fornecedor cadastrado com este CPF/CNPJ.");
            }
            return FornecedorMapper.toResponse(fornecedorRepository.save(fornecedor));
        });
    }

    public FornecedorResponse atualizar(Long id, FornecedorUpdateRequest request) {
        if (!fornecedorRepository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Fornecedor não encontrado: " + id);
        }
        consultaCep.consultar(Documentos.somenteDigitos(request.cep()));
        return transacao.execute(status -> {
            Fornecedor fornecedor = buscarEntidade(id);
            FornecedorMapper.aplicarAtualizacao(fornecedor, request);
            validarPessoaFisica(fornecedor);
            regraParana.validarFornecedor(fornecedor, empresaRepository.findByFornecedoresId(id));
            return FornecedorMapper.toResponse(fornecedorRepository.save(fornecedor));
        });
    }

    @Transactional
    public void deletar(Long id) {
        Fornecedor fornecedor = buscarEntidade(id);
        if (produtoRepository.existsByFornecedorId(id)) {
            throw new ConflitoException("Fornecedor possui produtos cadastrados e não pode ser excluído.");
        }
        fornecedor.getEmpresas().forEach(e -> e.getFornecedores().remove(fornecedor));
        fornecedorRepository.delete(fornecedor);
    }

    private Fornecedor buscarEntidade(Long id) {
        return fornecedorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Fornecedor não encontrado: " + id));
    }

    private void validarPessoaFisica(Fornecedor fornecedor) {
        boolean pessoaFisica = Documentos.ehCpf(fornecedor.getCpfCnpj());
        if (pessoaFisica && (fornecedor.getRg() == null || fornecedor.getDataNascimento() == null)) {
            throw new RegraNegocioException(
                    "Fornecedor pessoa física (CPF) exige RG e data de nascimento.");
        }
    }
}

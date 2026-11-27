package com.pedrolemos.estoque.service;

import com.pedrolemos.estoque.dto.fornecedor.FornecedorRequest;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorResponse;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorUpdateRequest;
import com.pedrolemos.estoque.exception.ConflitoException;
import com.pedrolemos.estoque.exception.RecursoNaoEncontradoException;
import com.pedrolemos.estoque.exception.RegraNegocioException;
import com.pedrolemos.estoque.mapper.FornecedorMapper;
import com.pedrolemos.estoque.model.Fornecedor;
import com.pedrolemos.estoque.repository.FornecedorRepository;
import com.pedrolemos.estoque.validation.Documentos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class FornecedorService {

    private final FornecedorRepository fornecedorRepository;

    public FornecedorService(FornecedorRepository fornecedorRepository) {
        this.fornecedorRepository = fornecedorRepository;
    }

    @Transactional(readOnly = true)
    public List<FornecedorResponse> listar() {
        return paraResponses(fornecedorRepository.findAll());
    }

    @Transactional(readOnly = true)
    public List<FornecedorResponse> buscarPorNome(String nome) {
        return paraResponses(fornecedorRepository.findByNomeContainingIgnoreCase(nome));
    }

    @Transactional(readOnly = true)
    public List<FornecedorResponse> buscarPorCpfCnpj(String cpfCnpj) {
        return paraResponses(fornecedorRepository.findByCpfCnpj(Documentos.somenteDigitos(cpfCnpj)));
    }

    @Transactional(readOnly = true)
    public List<FornecedorResponse> buscarPorNomeECpfCnpj(String nome, String cpfCnpj) {
        return paraResponses(fornecedorRepository.findByNomeContainingIgnoreCaseAndCpfCnpj(
                nome, Documentos.somenteDigitos(cpfCnpj)));
    }

    @Transactional(readOnly = true)
    public FornecedorResponse buscarPorId(Long id) {
        return FornecedorMapper.toResponse(buscarEntidade(id));
    }

    @Transactional
    public FornecedorResponse criar(FornecedorRequest request) {
        Fornecedor fornecedor = FornecedorMapper.toEntity(request);
        validarPessoaFisica(fornecedor);
        if (fornecedorRepository.existsByCpfCnpj(fornecedor.getCpfCnpj())) {
            throw new ConflitoException("Já existe um fornecedor cadastrado com este CPF/CNPJ.");
        }
        return FornecedorMapper.toResponse(fornecedorRepository.save(fornecedor));
    }

    @Transactional
    public FornecedorResponse atualizar(Long id, FornecedorUpdateRequest request) {
        Fornecedor fornecedor = buscarEntidade(id);
        FornecedorMapper.aplicarAtualizacao(fornecedor, request);
        validarPessoaFisica(fornecedor);
        return FornecedorMapper.toResponse(fornecedorRepository.save(fornecedor));
    }

    @Transactional
    public void deletar(Long id) {
        Fornecedor fornecedor = buscarEntidade(id);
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

    private List<FornecedorResponse> paraResponses(List<Fornecedor> fornecedores) {
        return fornecedores.stream().map(FornecedorMapper::toResponse).toList();
    }
}

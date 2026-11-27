package com.pedrolemos.estoque.service;

import com.pedrolemos.estoque.dto.empresa.EmpresaRequest;
import com.pedrolemos.estoque.dto.empresa.EmpresaResponse;
import com.pedrolemos.estoque.dto.empresa.EmpresaUpdateRequest;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorResponse;
import com.pedrolemos.estoque.exception.ConflitoException;
import com.pedrolemos.estoque.exception.RecursoNaoEncontradoException;
import com.pedrolemos.estoque.mapper.EmpresaMapper;
import com.pedrolemos.estoque.mapper.FornecedorMapper;
import com.pedrolemos.estoque.model.Empresa;
import com.pedrolemos.estoque.model.Fornecedor;
import com.pedrolemos.estoque.repository.EmpresaRepository;
import com.pedrolemos.estoque.repository.FornecedorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class EmpresaService {

    private final EmpresaRepository empresaRepository;
    private final FornecedorRepository fornecedorRepository;

    public EmpresaService(EmpresaRepository empresaRepository,
                          FornecedorRepository fornecedorRepository) {
        this.empresaRepository = empresaRepository;
        this.fornecedorRepository = fornecedorRepository;
    }

    @Transactional(readOnly = true)
    public List<EmpresaResponse> listar() {
        return empresaRepository.findAll().stream()
                .map(EmpresaMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EmpresaResponse buscarPorId(Long id) {
        return EmpresaMapper.toResponse(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public List<FornecedorResponse> listarFornecedores(Long id) {
        return buscarEntidade(id).getFornecedores().stream()
                .sorted((a, b) -> a.getId().compareTo(b.getId()))
                .map(FornecedorMapper::toResponse)
                .toList();
    }

    @Transactional
    public EmpresaResponse criar(EmpresaRequest request) {
        Empresa empresa = EmpresaMapper.toEntity(request);
        if (empresaRepository.existsByCnpj(empresa.getCnpj())) {
            throw new ConflitoException("Já existe uma empresa cadastrada com este CNPJ.");
        }
        empresa.setFornecedores(resolverFornecedores(request.fornecedorIds()));
        return EmpresaMapper.toResponse(empresaRepository.save(empresa));
    }

    @Transactional
    public EmpresaResponse atualizar(Long id, EmpresaUpdateRequest request) {
        Empresa empresa = buscarEntidade(id);
        EmpresaMapper.aplicarAtualizacao(empresa, request);
        Set<Fornecedor> novos = resolverFornecedores(request.fornecedorIds());
        empresa.getFornecedores().clear();
        empresa.getFornecedores().addAll(novos);
        return EmpresaMapper.toResponse(empresaRepository.save(empresa));
    }

    @Transactional
    public void deletar(Long id) {
        empresaRepository.delete(buscarEntidade(id));
    }

    private Empresa buscarEntidade(Long id) {
        return empresaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empresa não encontrada: " + id));
    }

    private Set<Fornecedor> resolverFornecedores(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }
        Map<Long, Fornecedor> encontrados = fornecedorRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Fornecedor::getId, Function.identity()));
        for (Long id : ids) {
            if (!encontrados.containsKey(id)) {
                throw new RecursoNaoEncontradoException("Fornecedor não encontrado: " + id);
            }
        }
        return new HashSet<>(encontrados.values());
    }
}

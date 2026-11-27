package com.pedrolemos.estoque.service;

import com.pedrolemos.estoque.cep.ConsultaCep;
import com.pedrolemos.estoque.cep.Endereco;
import com.pedrolemos.estoque.domain.RegraFornecedorMenorNoParana;
import com.pedrolemos.estoque.dto.PageResponse;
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
import com.pedrolemos.estoque.repository.EmpresaSpecifications;
import com.pedrolemos.estoque.repository.FornecedorRepository;
import com.pedrolemos.estoque.repository.PedidoRepository;
import com.pedrolemos.estoque.validation.Documentos;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class EmpresaService {

    private final EmpresaRepository empresaRepository;
    private final FornecedorRepository fornecedorRepository;
    private final PedidoRepository pedidoRepository;
    private final ConsultaCep consultaCep;
    private final RegraFornecedorMenorNoParana regraParana;
    private final TransactionTemplate transacao;

    public EmpresaService(EmpresaRepository empresaRepository,
                          FornecedorRepository fornecedorRepository,
                          PedidoRepository pedidoRepository,
                          ConsultaCep consultaCep,
                          RegraFornecedorMenorNoParana regraParana,
                          PlatformTransactionManager transactionManager) {
        this.empresaRepository = empresaRepository;
        this.fornecedorRepository = fornecedorRepository;
        this.pedidoRepository = pedidoRepository;
        this.consultaCep = consultaCep;
        this.regraParana = regraParana;
        this.transacao = new TransactionTemplate(transactionManager);
    }

    @Transactional(readOnly = true)
    public PageResponse<EmpresaResponse> listar(String nome, String cnpj, Pageable pageable) {
        return PageResponse.de(
                empresaRepository.findAll(EmpresaSpecifications.filtrar(nome, cnpj), pageable),
                EmpresaMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public EmpresaResponse buscarPorId(Long id) {
        return EmpresaMapper.toResponse(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public List<FornecedorResponse> listarFornecedores(Long id) {
        return buscarEntidade(id).getFornecedores().stream()
                .sorted(Comparator.comparing(Fornecedor::getId))
                .map(FornecedorMapper::toResponse)
                .toList();
    }

    public EmpresaResponse criar(EmpresaRequest request) {
        Endereco endereco = consultaCep.consultar(Documentos.somenteDigitos(request.cep()));
        return transacao.execute(status -> {
            Empresa empresa = EmpresaMapper.toEntity(request);
            if (empresaRepository.existsByCnpj(empresa.getCnpj())) {
                throw new ConflitoException("Já existe uma empresa cadastrada com este CNPJ.");
            }
            Set<Fornecedor> fornecedores = resolverFornecedores(request.fornecedorIds());
            regraParana.validarVinculos(endereco.uf(), fornecedores);
            empresa.setUf(endereco.uf());
            empresa.setFornecedores(fornecedores);
            return EmpresaMapper.toResponse(empresaRepository.save(empresa));
        });
    }

    public EmpresaResponse atualizar(Long id, EmpresaUpdateRequest request) {
        if (!empresaRepository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Empresa não encontrada: " + id);
        }
        Endereco endereco = consultaCep.consultar(Documentos.somenteDigitos(request.cep()));
        return transacao.execute(status -> {
            Empresa empresa = buscarEntidade(id);
            EmpresaMapper.aplicarAtualizacao(empresa, request);
            Set<Fornecedor> novos = resolverFornecedores(request.fornecedorIds());
            regraParana.validarVinculos(endereco.uf(), novos);
            empresa.setUf(endereco.uf());
            empresa.getFornecedores().clear();
            empresa.getFornecedores().addAll(novos);
            return EmpresaMapper.toResponse(empresaRepository.save(empresa));
        });
    }

    @Transactional
    public void deletar(Long id) {
        Empresa empresa = buscarEntidade(id);
        if (pedidoRepository.existsByEmpresaId(id)) {
            throw new ConflitoException("Empresa possui pedidos e não pode ser excluída.");
        }
        empresaRepository.delete(empresa);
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

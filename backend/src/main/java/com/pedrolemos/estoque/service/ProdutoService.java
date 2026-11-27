package com.pedrolemos.estoque.service;

import com.pedrolemos.estoque.dto.PageResponse;
import com.pedrolemos.estoque.dto.estoque.EntradaEstoqueRequest;
import com.pedrolemos.estoque.dto.estoque.MovimentacaoResponse;
import com.pedrolemos.estoque.dto.produto.ProdutoRequest;
import com.pedrolemos.estoque.dto.produto.ProdutoResponse;
import com.pedrolemos.estoque.dto.produto.ProdutoUpdateRequest;
import com.pedrolemos.estoque.exception.ConflitoException;
import com.pedrolemos.estoque.exception.RecursoNaoEncontradoException;
import com.pedrolemos.estoque.exception.RegraNegocioException;
import com.pedrolemos.estoque.mapper.MovimentacaoMapper;
import com.pedrolemos.estoque.mapper.ProdutoMapper;
import com.pedrolemos.estoque.model.Fornecedor;
import com.pedrolemos.estoque.model.Produto;
import com.pedrolemos.estoque.repository.FornecedorRepository;
import com.pedrolemos.estoque.repository.MovimentacaoEstoqueRepository;
import com.pedrolemos.estoque.repository.ProdutoRepository;
import com.pedrolemos.estoque.repository.ProdutoSpecifications;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProdutoService {

    private final ProdutoRepository produtoRepository;
    private final FornecedorRepository fornecedorRepository;
    private final MovimentacaoEstoqueRepository movimentacaoRepository;
    private final EstoqueService estoqueService;
    private final Clock clock;

    public ProdutoService(ProdutoRepository produtoRepository,
                          FornecedorRepository fornecedorRepository,
                          MovimentacaoEstoqueRepository movimentacaoRepository,
                          EstoqueService estoqueService,
                          Clock clock) {
        this.produtoRepository = produtoRepository;
        this.fornecedorRepository = fornecedorRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.estoqueService = estoqueService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProdutoResponse> listar(String nome, String sku, Long fornecedorId,
                                                Boolean ativo, Pageable pageable) {
        return PageResponse.de(
                produtoRepository.findAll(ProdutoSpecifications.filtrar(nome, sku, fornecedorId, ativo), pageable),
                ProdutoMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public ProdutoResponse buscarPorId(Long id) {
        return ProdutoMapper.toResponse(buscarEntidade(id));
    }

    @Transactional
    public ProdutoResponse criar(ProdutoRequest request) {
        Fornecedor fornecedor = fornecedorRepository.findById(request.fornecedorId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Fornecedor não encontrado: " + request.fornecedorId()));
        String sku = request.sku().trim();
        if (produtoRepository.existsBySku(sku)) {
            throw new ConflitoException("Já existe um produto com o SKU " + sku + ".");
        }
        Produto produto = new Produto();
        produto.setSku(sku);
        produto.setNome(request.nome().trim());
        produto.setPreco(ProdutoMapper.dinheiro(request.preco()));
        produto.setFornecedor(fornecedor);
        produto.setCriadoEm(LocalDateTime.now(clock));
        return ProdutoMapper.toResponse(produtoRepository.save(produto));
    }

    @Transactional
    public ProdutoResponse atualizar(Long id, ProdutoUpdateRequest request) {
        Produto produto = buscarEntidade(id);
        produto.setNome(request.nome().trim());
        produto.setPreco(ProdutoMapper.dinheiro(request.preco()));
        produto.setAtivo(request.ativo());
        return ProdutoMapper.toResponse(produto);
    }

    @Transactional
    public void desativar(Long id) {
        buscarEntidade(id).setAtivo(false);
    }

    @Transactional
    public MovimentacaoResponse registrarEntrada(Long id, EntradaEstoqueRequest request, String usuario) {
        Produto produto = buscarEntidade(id);
        if (!produto.isAtivo()) {
            throw new RegraNegocioException("Produto inativo: SKU " + produto.getSku() + ".");
        }
        return MovimentacaoMapper.toResponse(
                estoqueService.entrar(produto, request.quantidade(), request.observacao(), usuario));
    }

    @Transactional(readOnly = true)
    public PageResponse<MovimentacaoResponse> listarMovimentacoes(Long produtoId, Pageable pageable) {
        buscarEntidade(produtoId);
        return PageResponse.de(
                movimentacaoRepository.findByProdutoId(produtoId, pageable),
                MovimentacaoMapper::toResponse);
    }

    private Produto buscarEntidade(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado: " + id));
    }
}

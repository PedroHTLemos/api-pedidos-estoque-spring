package com.pedrolemos.estoque.repository;

import com.pedrolemos.estoque.model.Produto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProdutoRepository extends JpaRepository<Produto, Long>, JpaSpecificationExecutor<Produto> {

    boolean existsBySku(String sku);

    boolean existsByFornecedorId(Long fornecedorId);

    @Modifying(flushAutomatically = true)
    @Query("update Produto p set p.estoque = p.estoque - :quantidade "
            + "where p.id = :id and p.estoque >= :quantidade and p.ativo = true")
    int baixarEstoque(@Param("id") Long id, @Param("quantidade") int quantidade);

    @Modifying(flushAutomatically = true)
    @Query("update Produto p set p.estoque = p.estoque + :quantidade where p.id = :id")
    int adicionarEstoque(@Param("id") Long id, @Param("quantidade") int quantidade);
}

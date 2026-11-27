package com.pedrolemos.estoque.repository;

import com.pedrolemos.estoque.model.Fornecedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface FornecedorRepository extends JpaRepository<Fornecedor, Long>, JpaSpecificationExecutor<Fornecedor> {

    boolean existsByCpfCnpj(String cpfCnpj);

    @Query("select count(f) from Fornecedor f where length(f.cpfCnpj) = 11")
    long contarPessoasFisicas();
}

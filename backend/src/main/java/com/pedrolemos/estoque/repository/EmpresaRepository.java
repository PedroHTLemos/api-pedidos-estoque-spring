package com.pedrolemos.estoque.repository;

import com.pedrolemos.estoque.model.Empresa;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface EmpresaRepository extends JpaRepository<Empresa, Long>, JpaSpecificationExecutor<Empresa> {

    boolean existsByCnpj(String cnpj);

    List<Empresa> findByFornecedoresId(Long fornecedorId);
}

package com.pedrolemos.estoque.repository;

import com.pedrolemos.estoque.model.Empresa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmpresaRepository extends JpaRepository<Empresa, Long> {
    Optional<Empresa> findByCnpj(String cnpj);
    Optional<Empresa> findByNomeFantasia(String nomeFantasia);
    boolean existsByCnpj(String cnpj);
}

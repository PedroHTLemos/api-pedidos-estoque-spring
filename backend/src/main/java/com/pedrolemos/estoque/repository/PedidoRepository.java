package com.pedrolemos.estoque.repository;

import com.pedrolemos.estoque.model.Pedido;
import com.pedrolemos.estoque.model.StatusPedido;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PedidoRepository extends JpaRepository<Pedido, Long>, JpaSpecificationExecutor<Pedido> {

    boolean existsByEmpresaId(Long empresaId);

    @Query("select p.id as id, e.nomeFantasia as empresa, "
            + "(select count(i) from ItemPedido i where i.pedido = p) as quantidadeItens, "
            + "p.total as total, p.status as status, p.criadoEm as criadoEm "
            + "from Pedido p join p.empresa e order by p.criadoEm desc, p.id desc")
    List<PedidoRecenteView> findRecentes(Pageable pageable);

    long countByStatusAndCriadoEmGreaterThanEqualAndCriadoEmLessThan(StatusPedido status,
                                                                     LocalDateTime inicio,
                                                                     LocalDateTime fim);

    @Query("select sum(p.total) from Pedido p "
            + "where p.status = :status and p.criadoEm >= :inicio and p.criadoEm < :fim")
    BigDecimal somarTotalPorStatusNoPeriodo(@Param("status") StatusPedido status,
                                            @Param("inicio") LocalDateTime inicio,
                                            @Param("fim") LocalDateTime fim);

    @Override
    @EntityGraph(attributePaths = "empresa")
    Page<Pedido> findAll(Specification<Pedido> spec, Pageable pageable);

    @Modifying(flushAutomatically = true)
    @Query("update Pedido p set p.status = :novo, p.canceladoEm = :agora where p.id = :id and p.status = :atual")
    int transicionarStatus(@Param("id") Long id,
                           @Param("atual") StatusPedido atual,
                           @Param("novo") StatusPedido novo,
                           @Param("agora") LocalDateTime agora);
}

package com.pedrolemos.estoque.repository;

import com.pedrolemos.estoque.model.Pedido;
import com.pedrolemos.estoque.model.StatusPedido;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PedidoRepository extends JpaRepository<Pedido, Long>, JpaSpecificationExecutor<Pedido> {

    boolean existsByEmpresaId(Long empresaId);

    @Modifying(flushAutomatically = true)
    @Query("update Pedido p set p.status = :novo, p.canceladoEm = :agora where p.id = :id and p.status = :atual")
    int transicionarStatus(@Param("id") Long id,
                           @Param("atual") StatusPedido atual,
                           @Param("novo") StatusPedido novo,
                           @Param("agora") LocalDateTime agora);
}

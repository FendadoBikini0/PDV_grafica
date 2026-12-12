package com.example.demo.repository;

import com.example.demo.entity.Pedido;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    boolean existsByNumero(String numero);

    @EntityGraph(attributePaths = {"cliente", "responsavel", "pagamentos"})
    List<Pedido> findAllByOrderByDataDesc();

    @EntityGraph(attributePaths = {
        "cliente", "responsavel", "itens", "itens.produto", "itens.servico"
    })
    Optional<Pedido> findComDetalhesById(Long id);

    @Query("select count(p) > 0 from Pagamento p where p.pedido.id = :pedidoId")
    boolean possuiPagamentos(@Param("pedidoId") Long pedidoId);

    boolean existsByNumeroAndIdNot(String numero, Long id);
}

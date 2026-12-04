package com.example.demo.repository;

import com.example.demo.entity.Pedido;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    boolean existsByNumero(String numero);

    @EntityGraph(attributePaths = {"cliente", "responsavel"})
    List<Pedido> findAllByOrderByDataDesc();
    boolean existsByNumeroAndIdNot(String numero, Long id);
}

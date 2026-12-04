package com.example.demo.service;

import com.example.demo.entity.ItemPedido;
import com.example.demo.entity.Pedido;
import com.example.demo.entity.Produto;
import com.example.demo.repository.PedidoRepository;
import com.example.demo.repository.ProdutoRepository;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final ProdutoRepository produtoRepository;

    public PedidoService(
            PedidoRepository pedidoRepository,
            ProdutoRepository produtoRepository) {
        this.pedidoRepository = pedidoRepository;
        this.produtoRepository = produtoRepository;
    }

    @Transactional(readOnly = true)
    public boolean numeroExiste(String numero) {
        return pedidoRepository.existsByNumero(numero);
    }

    @Transactional
    public Pedido criarPedido(Pedido pedido) {
        if (pedido.getNumero() == null || pedido.getNumero().isBlank()) {
            throw new IllegalArgumentException("O número do pedido é obrigatório.");
        }

        if (numeroExiste(pedido.getNumero())) {
            throw new IllegalArgumentException("Já existe um pedido com esse número.");
        }

        if (pedido.getCliente() == null || pedido.getResponsavel() == null) {
            throw new IllegalArgumentException(
                "O cliente e o funcionário responsável são obrigatórios."
            );
        }

        if (pedido.getItens() == null || pedido.getItens().isEmpty()) {
            throw new IllegalArgumentException("O pedido precisa ter pelo menos um item.");
        }

        if (pedido.getDesconto() == null) {
            pedido.setDesconto(BigDecimal.ZERO);
        }

        for (ItemPedido item : pedido.getItens()) {
            if (item == null) {
                throw new IllegalArgumentException("Os dados do item são inválidos.");
            }

            if ((item.getProduto() == null) == (item.getServico() == null)) {
                throw new IllegalArgumentException(
                    "Cada item deve estar associado a um produto ou a um serviço, mas não aos dois."
                );
            }

            if (item.getProduto() != null && !item.getProduto().isAtivo()) {
                throw new IllegalArgumentException(
                    "O produto " + item.getProduto().getNome()
                            + " está desativado e não pode ser incluído em novos pedidos."
                );
            }

            if (item.getQuantidade() == null || item.getQuantidade() <= 0) {
                throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
            }

            if (item.getPrecoUnitario() == null
                    || item.getPrecoUnitario().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(
                    "O preço unitário deve ser informado e não pode ser negativo."
                );
            }

            item.setPedido(pedido);
        }

        try {
            pedido.calcularTotal();
        } catch (IllegalStateException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }

        return pedidoRepository.save(pedido);
    }

    @Transactional
    public Pedido atualizarPedido(Long pedidoId, Pedido dadosAtualizados) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Pedido não encontrado."));

        if ("ENTREGUE".equalsIgnoreCase(pedido.getStatus())) {
            throw new IllegalArgumentException(
                    "Pedidos entregues não podem ser editados.");
        }

        if (pedido.getPagamentos() != null
                && !pedido.getPagamentos().isEmpty()) {
            throw new IllegalArgumentException(
                    "Este pedido possui pagamentos vinculados e não pode ser editado.");
        }

        validarDadosBasicos(dadosAtualizados);
        if (pedidoRepository.existsByNumeroAndIdNot(
                dadosAtualizados.getNumero(), pedidoId)) {
            throw new IllegalArgumentException("Já existe um pedido com esse número.");
        }
        validarItens(dadosAtualizados);

        pedido.setNumero(dadosAtualizados.getNumero());
        pedido.setCliente(dadosAtualizados.getCliente());
        pedido.setResponsavel(dadosAtualizados.getResponsavel());
        pedido.setDesconto(normalizarDesconto(dadosAtualizados.getDesconto()));

        pedido.getItens().clear();
        for (ItemPedido item : dadosAtualizados.getItens()) {
            pedido.adicionarItem(item);
        }

        try {
            pedido.calcularTotal();
        } catch (IllegalStateException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }

        return pedidoRepository.save(pedido);
    }

    @Transactional
    public Pedido entregarPedido(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Pedido não encontrado."));

        return entregarPedido(pedido);
    }

    @Transactional
    public Pedido avancarPedido(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Pedido não encontrado."));

        String status = pedido.getStatus();
        if (status == null) {
            throw new IllegalArgumentException("O status do pedido é inválido.");
        }

        switch (status.toUpperCase(Locale.ROOT)) {
            case "ABERTO" -> pedido.setStatus("EM PRODUÇÃO");
            case "EM PRODUÇÃO" -> pedido.setStatus("PRONTO");
            case "PRONTO" -> {
                return entregarPedido(pedido);
            }
            case "ENTREGUE" -> throw new IllegalArgumentException(
                    "Este pedido já foi entregue.");
            default -> throw new IllegalArgumentException(
                    "O pedido possui um status inválido para avançar.");
        }

        return pedidoRepository.save(pedido);
    }

    @Transactional
    public void excluirPedido(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Pedido não encontrado."));

        if (pedido.getPagamentos() != null
                && !pedido.getPagamentos().isEmpty()) {
            throw new IllegalArgumentException(
                    "Este pedido possui pagamentos vinculados e não pode ser excluído.");
        }

        if ("ENTREGUE".equalsIgnoreCase(pedido.getStatus())) {
            Map<Long, Integer> quantidades = new HashMap<>();
            Map<Long, Produto> produtos = new HashMap<>();

            for (ItemPedido item : pedido.getItens()) {
                if (item == null) {
                    throw new IllegalArgumentException(
                            "O pedido possui um item inválido.");
                }

                if (item.getProduto() == null) {
                    continue;
                }

                Produto produto = item.getProduto();
                if (produto.getId() == null
                        || produto.getEstoque() == null
                        || produto.getEstoque() < 0
                        || item.getQuantidade() == null
                        || item.getQuantidade() <= 0) {
                    throw new IllegalArgumentException(
                            "Estoque ou quantidade inválida para o produto: "
                                    + produto.getNome());
                }

                try {
                    quantidades.merge(
                            produto.getId(),
                            item.getQuantidade(),
                            Math::addExact);
                } catch (ArithmeticException exception) {
                    throw new IllegalArgumentException(
                            "A quantidade a devolver ultrapassa o limite permitido.",
                            exception);
                }
                produtos.put(produto.getId(), produto);
            }

            Map<Long, Integer> estoquesAtualizados = new HashMap<>();
            try {
                for (Map.Entry<Long, Integer> entrada : quantidades.entrySet()) {
                    Produto produto = produtos.get(entrada.getKey());
                    estoquesAtualizados.put(
                            entrada.getKey(),
                            Math.addExact(
                                    produto.getEstoque(),
                                    entrada.getValue()));
                }
            } catch (ArithmeticException exception) {
                throw new IllegalArgumentException(
                        "O estoque ultrapassa o limite permitido.", exception);
            }

            for (Map.Entry<Long, Integer> entrada : estoquesAtualizados.entrySet()) {
                Produto produto = produtos.get(entrada.getKey());
                produto.setEstoque(entrada.getValue());
                produtoRepository.save(produto);
            }
        }

        pedidoRepository.delete(pedido);
    }

    private void validarDadosBasicos(Pedido pedido) {
        if (pedido.getNumero() == null || pedido.getNumero().isBlank()) {
            throw new IllegalArgumentException("O número do pedido é obrigatório.");
        }
        if (pedido.getCliente() == null || pedido.getResponsavel() == null) {
            throw new IllegalArgumentException(
                "O cliente e o funcionário responsável são obrigatórios."
            );
        }
        if (pedido.getItens() == null || pedido.getItens().isEmpty()) {
            throw new IllegalArgumentException("O pedido precisa ter pelo menos um item.");
        }
    }

    private void validarItens(Pedido pedido) {
        for (ItemPedido item : pedido.getItens()) {
            if (item == null) {
                throw new IllegalArgumentException("Os dados do item são inválidos.");
            }

            if ((item.getProduto() == null) == (item.getServico() == null)) {
                throw new IllegalArgumentException(
                    "Cada item deve estar associado a um produto ou a um serviço, mas não aos dois."
                );
            }

            if (item.getProduto() != null && !item.getProduto().isAtivo()) {
                throw new IllegalArgumentException(
                    "O produto " + item.getProduto().getNome()
                            + " está desativado e não pode ser incluído em pedidos."
                );
            }

            if (item.getQuantidade() == null || item.getQuantidade() <= 0) {
                throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
            }

            if (item.getPrecoUnitario() == null
                    || item.getPrecoUnitario().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(
                    "O preço unitário deve ser informado e não pode ser negativo."
                );
            }

            item.setPedido(pedido);
        }
    }

    private BigDecimal normalizarDesconto(BigDecimal desconto) {
        return desconto == null ? BigDecimal.ZERO : desconto;
    }

    private Pedido entregarPedido(Pedido pedido) {
        if ("ENTREGUE".equalsIgnoreCase(pedido.getStatus())) {
            throw new IllegalArgumentException(
                    "Este pedido já foi entregue.");
        }

        if (!"PRONTO".equalsIgnoreCase(pedido.getStatus())) {
            throw new IllegalArgumentException(
                    "Somente pedidos prontos podem ser entregues.");
        }

        Map<Long, Integer> quantidades = new HashMap<>();
        Map<Long, Produto> produtos = new HashMap<>();

        for (ItemPedido item : pedido.getItens()) {
            if (item.getProduto() == null) {
                continue;
            }

            Produto produto = item.getProduto();

            if (produto.getEstoque() == null || produto.getEstoque() < 0) {
                throw new IllegalArgumentException(
                        "Estoque inválido para o produto: " + produto.getNome());
            }
            if (item.getQuantidade() == null || item.getQuantidade() <= 0) {
                throw new IllegalArgumentException(
                        "Quantidade inválida para o produto: " + produto.getNome());
            }

            Long produtoId = produto.getId();
            quantidades.merge(produtoId, item.getQuantidade(), Integer::sum);
            produtos.put(produtoId, produto);
        }

        for (Map.Entry<Long, Integer> entrada : quantidades.entrySet()) {
            Produto produto = produtos.get(entrada.getKey());

            if (produto.getEstoque() < entrada.getValue()) {
                throw new IllegalArgumentException(
                        "Estoque insuficiente para o produto: " + produto.getNome());
            }
        }

        for (Map.Entry<Long, Integer> entrada : quantidades.entrySet()) {
            Produto produto = produtos.get(entrada.getKey());
            produto.setEstoque(produto.getEstoque() - entrada.getValue());
            produtoRepository.save(produto);
        }

        pedido.setStatus("ENTREGUE");
        return pedidoRepository.save(pedido);
    }
}

package com.example.demo.service;

import com.example.demo.entity.Cliente;
import com.example.demo.entity.Funcionario;
import com.example.demo.entity.ItemPedido;
import com.example.demo.entity.Pagamento;
import com.example.demo.entity.Pedido;
import com.example.demo.entity.Produto;
import com.example.demo.entity.Servico;
import com.example.demo.repository.PedidoRepository;
import com.example.demo.repository.ProdutoRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @InjectMocks
    private PedidoService pedidoService;

    @Test
    void deveCriarPedidoECalcularTotal() {
        when(pedidoRepository.existsByNumero("PED-001"))
                .thenReturn(false);

        when(pedidoRepository.save(any(Pedido.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        Pedido pedido = new Pedido();
        pedido.setNumero("PED-001");
        pedido.setCliente(new Cliente());
        pedido.setResponsavel(new Funcionario());

        ItemPedido item = new ItemPedido();
        item.setProduto(new Produto());
        item.setQuantidade(2);
        item.setPrecoUnitario(new BigDecimal("15.00"));

        pedido.adicionarItem(item);

        Pedido resultado = pedidoService.criarPedido(pedido);

        assertEquals(
                new BigDecimal("30.00"),
                resultado.getTotal()
        );

        assertSame(pedido, resultado);
        verify(pedidoRepository).save(pedido);
    }

    @Test
    void deveAplicarDescontoAoTotalDoPedido() {
        when(pedidoRepository.existsByNumero("PED-DESCONTO"))
                .thenReturn(false);
        when(pedidoRepository.save(any(Pedido.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        Pedido pedido = criarPedidoComUmItem("PED-DESCONTO", new BigDecimal("30.00"));
        pedido.setDesconto(new BigDecimal("5.00"));

        Pedido resultado = pedidoService.criarPedido(pedido);

        assertEquals(new BigDecimal("25.00"), resultado.getTotal());
        assertEquals(new BigDecimal("5.00"), resultado.getDesconto());
        verify(pedidoRepository).save(pedido);
        verifyNoInteractions(produtoRepository);
    }

    @Test
    void descontoNuloEquivaleAZero() {
        when(pedidoRepository.existsByNumero("PED-SEM-DESCONTO"))
                .thenReturn(false);
        when(pedidoRepository.save(any(Pedido.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        Pedido pedido = criarPedidoComUmItem(
                "PED-SEM-DESCONTO", new BigDecimal("30.00"));
        pedido.setDesconto(null);

        Pedido resultado = pedidoService.criarPedido(pedido);

        assertEquals(BigDecimal.ZERO, resultado.getDesconto());
        assertEquals(new BigDecimal("30.00"), resultado.getTotal());
        verify(pedidoRepository).save(pedido);
    }

    @Test
    void rejeitaDescontoNegativoOuMaiorQueSubtotal() {
        Pedido descontoNegativo = criarPedidoComUmItem(
                "PED-DESCONTO-NEG", new BigDecimal("30.00"));
        descontoNegativo.setDesconto(new BigDecimal("-0.01"));

        assertThrows(
                IllegalStateException.class,
                () -> descontoNegativo.calcularTotal());

        Pedido descontoExcessivo = criarPedidoComUmItem(
                "PED-DESCONTO-EXCESSIVO", new BigDecimal("30.00"));
        descontoExcessivo.setDesconto(new BigDecimal("30.01"));

        assertThrows(
                IllegalStateException.class,
                () -> descontoExcessivo.calcularTotal());
    }

    @Test
    void rejeitaDescontosInvalidosComoErroDeValidacaoSemSalvarPedido() {
        when(pedidoRepository.existsByNumero(any())).thenReturn(false);
        Pedido descontoNegativo = criarPedidoComUmItem(
                "PED-DESCONTO-NEG-SERVICE", new BigDecimal("30.00"));
        descontoNegativo.setDesconto(new BigDecimal("-0.01"));

        IllegalArgumentException erroNegativo = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.criarPedido(descontoNegativo));
        assertEquals("O desconto não pode ser negativo.", erroNegativo.getMessage());

        Pedido descontoExcessivo = criarPedidoComUmItem(
                "PED-DESCONTO-EXCESSIVO-SERVICE", new BigDecimal("30.00"));
        descontoExcessivo.setDesconto(new BigDecimal("30.01"));

        IllegalArgumentException erroExcessivo = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.criarPedido(descontoExcessivo));
        assertEquals(
                "O desconto não pode ser maior que o subtotal.",
                erroExcessivo.getMessage());

        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    @Test
    void normalizaDescontoNuloAntesDeSalvarPedido() {
        when(pedidoRepository.existsByNumero("PED-DESCONTO-NULL-SERVICE"))
                .thenReturn(false);
        when(pedidoRepository.save(any(Pedido.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));
        Pedido pedido = criarPedidoComUmItem(
                "PED-DESCONTO-NULL-SERVICE", new BigDecimal("30.00"));
        pedido.setDesconto(null);

        Pedido resultado = pedidoService.criarPedido(pedido);

        assertEquals(BigDecimal.ZERO, resultado.getDesconto());
        assertEquals(new BigDecimal("30.00"), resultado.getTotal());
        verify(pedidoRepository).save(pedido);
    }

    @Test
    void deveRejeitarNumeroDuplicado() {
        when(pedidoRepository.existsByNumero("PED-001"))
                .thenReturn(true);

        Pedido pedido = new Pedido();
        pedido.setNumero("PED-001");

        assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.criarPedido(pedido)
        );

        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    @Test
    void deveRejeitarPedidoSemItens() {
        when(pedidoRepository.existsByNumero("PED-002"))
                .thenReturn(false);

        Pedido pedido = new Pedido();
        pedido.setNumero("PED-002");
        pedido.setCliente(new Cliente());
        pedido.setResponsavel(new Funcionario());

        assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.criarPedido(pedido)
        );

        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    @Test
    void deveRejeitarItemSemProdutoOuServico() {
        when(pedidoRepository.existsByNumero("PED-003"))
                .thenReturn(false);

        Pedido pedido = new Pedido();
        pedido.setNumero("PED-003");
        pedido.setCliente(new Cliente());
        pedido.setResponsavel(new Funcionario());

        ItemPedido item = new ItemPedido();
        item.setQuantidade(1);
        item.setPrecoUnitario(BigDecimal.ZERO);
        pedido.adicionarItem(item);

        assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.criarPedido(pedido)
        );

        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    @Test
    void deveRejeitarProdutoDesativadoEmNovoPedido() {
        when(pedidoRepository.existsByNumero("PED-004"))
                .thenReturn(false);

        Produto produto = new Produto();
        produto.setNome("Produto desativado");
        produto.setAtivo(false);

        Pedido pedido = new Pedido();
        pedido.setNumero("PED-004");
        pedido.setCliente(new Cliente());
        pedido.setResponsavel(new Funcionario());
        pedido.adicionarItem(criarItemProduto(produto, 1));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.criarPedido(pedido)
        );

        assertEquals(
                "O produto Produto desativado está desativado e não pode ser incluído em novos pedidos.",
                exception.getMessage());
        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    @Test
    void deveBaixarEstoqueAoEntregarPedidoEIgnorarServicos() {
        Produto produto = criarProduto(1L, "Produto A", 5);
        Pedido pedido = criarPedidoPronto(10L);
        pedido.adicionarItem(criarItemProduto(produto, 2));

        ItemPedido itemServico = new ItemPedido();
        itemServico.setServico(new Servico());
        itemServico.setQuantidade(3);
        itemServico.setPrecoUnitario(BigDecimal.ONE);
        pedido.adicionarItem(itemServico);

        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(pedido)).thenReturn(pedido);

        Pedido resultado = pedidoService.entregarPedido(10L);

        assertSame(pedido, resultado);
        assertEquals("ENTREGUE", pedido.getStatus());
        assertEquals(3, produto.getEstoque());
        verify(produtoRepository).save(produto);
        verify(pedidoRepository).save(pedido);
    }

    @Test
    void deveSomarLinhasDoMesmoProdutoAntesDeValidarEstoque() {
        Produto produto = criarProduto(2L, "Produto B", 5);
        Pedido pedido = criarPedidoPronto(11L);
        pedido.adicionarItem(criarItemProduto(produto, 2));
        pedido.adicionarItem(criarItemProduto(produto, 3));

        when(pedidoRepository.findById(11L)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(pedido)).thenReturn(pedido);

        pedidoService.entregarPedido(11L);

        assertEquals(0, produto.getEstoque());
        verify(produtoRepository).save(produto);
    }

    @Test
    void deveManterEstoqueIntactoSeAlgumProdutoNaoTiverEstoqueSuficiente() {
        Produto produtoDisponivel = criarProduto(3L, "Produto C", 4);
        Produto produtoInsuficiente = criarProduto(4L, "Produto D", 1);
        Pedido pedido = criarPedidoPronto(12L);
        pedido.adicionarItem(criarItemProduto(produtoDisponivel, 2));
        pedido.adicionarItem(criarItemProduto(produtoInsuficiente, 2));

        when(pedidoRepository.findById(12L)).thenReturn(Optional.of(pedido));

        assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.entregarPedido(12L)
        );

        assertEquals(4, produtoDisponivel.getEstoque());
        assertEquals(1, produtoInsuficiente.getEstoque());
        assertEquals("PRONTO", pedido.getStatus());
        verifyNoInteractions(produtoRepository);
        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    @Test
    void deveRejeitarSegundaEntregaSemBaixarEstoqueNovamente() {
        Produto produto = criarProduto(5L, "Produto E", 3);
        Pedido pedido = criarPedidoPronto(13L);
        pedido.adicionarItem(criarItemProduto(produto, 1));
        pedido.setStatus("ENTREGUE");

        when(pedidoRepository.findById(13L)).thenReturn(Optional.of(pedido));

        assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.entregarPedido(13L)
        );

        assertEquals(3, produto.getEstoque());
        verifyNoInteractions(produtoRepository);
        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    @Test
    void naoExcluiPedidoComPagamentosVinculados() {
        Pedido pedido = criarPedido(19L, "ABERTO");
        pedido.getPagamentos().add(new Pagamento());
        when(pedidoRepository.findById(19L)).thenReturn(Optional.of(pedido));

        IllegalArgumentException erro = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.excluirPedido(19L));

        assertEquals(
                "Este pedido possui pagamentos vinculados e não pode ser excluído.",
                erro.getMessage());
        verifyNoInteractions(produtoRepository);
        verify(pedidoRepository, never()).delete(any(Pedido.class));
    }

    @Test
    void excluiPedidoNaoEntregueSemAlterarEstoque() {
        Pedido pedido = criarPedido(20L, "EM PRODUÇÃO");
        Produto produto = criarProduto(7L, "Produto G", 5);
        pedido.adicionarItem(criarItemProduto(produto, 2));
        when(pedidoRepository.findById(20L)).thenReturn(Optional.of(pedido));

        pedidoService.excluirPedido(20L);

        assertEquals(5, produto.getEstoque());
        verifyNoInteractions(produtoRepository);
        verify(pedidoRepository).delete(pedido);
    }

    @Test
    void devolveEstoqueUmaVezPorProdutoAoExcluirPedidoEntregue() {
        Pedido pedido = criarPedido(21L, "ENTREGUE");
        Produto produto = criarProduto(8L, "Produto H", 3);
        pedido.adicionarItem(criarItemProduto(produto, 2));
        pedido.adicionarItem(criarItemProduto(produto, 1));
        ItemPedido itemServico = new ItemPedido();
        itemServico.setServico(new Servico());
        itemServico.setQuantidade(4);
        itemServico.setPrecoUnitario(BigDecimal.ONE);
        pedido.adicionarItem(itemServico);
        when(pedidoRepository.findById(21L)).thenReturn(Optional.of(pedido));

        pedidoService.excluirPedido(21L);

        assertEquals(6, produto.getEstoque());
        verify(produtoRepository).save(produto);
        verify(pedidoRepository).delete(pedido);
    }

    @Test
    void naoAlteraEstoqueNemExcluiSeDevolucaoUltrapassarLimite() {
        Pedido pedido = criarPedido(22L, "ENTREGUE");
        Produto produto = criarProduto(9L, "Produto I", Integer.MAX_VALUE);
        pedido.adicionarItem(criarItemProduto(produto, 1));
        when(pedidoRepository.findById(22L)).thenReturn(Optional.of(pedido));

        IllegalArgumentException erro = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.excluirPedido(22L));

        assertEquals("O estoque ultrapassa o limite permitido.", erro.getMessage());
        assertEquals(Integer.MAX_VALUE, produto.getEstoque());
        verifyNoInteractions(produtoRepository);
        verify(pedidoRepository, never()).delete(any(Pedido.class));
    }

    @Test
    void deveAvancarPedidoAbertoParaEmProducao() {
        Pedido pedido = criarPedido(14L, "ABERTO");
        when(pedidoRepository.findById(14L)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(pedido)).thenReturn(pedido);

        Pedido resultado = pedidoService.avancarPedido(14L);

        assertSame(pedido, resultado);
        assertEquals("EM PRODUÇÃO", pedido.getStatus());
        verifyNoInteractions(produtoRepository);
    }

    @Test
    void deveAvancarPedidoEmProducaoParaPronto() {
        Pedido pedido = criarPedido(15L, "EM PRODUÇÃO");
        when(pedidoRepository.findById(15L)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(pedido)).thenReturn(pedido);

        Pedido resultado = pedidoService.avancarPedido(15L);

        assertSame(pedido, resultado);
        assertEquals("PRONTO", pedido.getStatus());
        verifyNoInteractions(produtoRepository);
    }

    @Test
    void deveEntregarPedidoProntoAoAvancarEBaixarEstoque() {
        Produto produto = criarProduto(6L, "Produto F", 3);
        Pedido pedido = criarPedido(16L, "PRONTO");
        pedido.adicionarItem(criarItemProduto(produto, 2));
        when(pedidoRepository.findById(16L)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(pedido)).thenReturn(pedido);

        Pedido resultado = pedidoService.avancarPedido(16L);

        assertSame(pedido, resultado);
        assertEquals("ENTREGUE", pedido.getStatus());
        assertEquals(1, produto.getEstoque());
        verify(produtoRepository).save(produto);
        verify(pedidoRepository).save(pedido);
    }

    @Test
    void deveRejeitarAvancoDePedidoEntregue() {
        Pedido pedido = criarPedido(17L, "ENTREGUE");
        when(pedidoRepository.findById(17L)).thenReturn(Optional.of(pedido));

        assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.avancarPedido(17L)
        );

        assertEquals("ENTREGUE", pedido.getStatus());
        verifyNoInteractions(produtoRepository);
        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    @Test
    void deveRejeitarAvancoDePedidoComStatusDesconhecido() {
        Pedido pedido = criarPedido(18L, "CANCELADO");
        when(pedidoRepository.findById(18L)).thenReturn(Optional.of(pedido));

        assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.avancarPedido(18L)
        );

        assertEquals("CANCELADO", pedido.getStatus());
        verifyNoInteractions(produtoRepository);
        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    private Produto criarProduto(Long id, String nome, int estoque) {
        Produto produto = new Produto();
        produto.setId(id);
        produto.setNome(nome);
        produto.setEstoque(estoque);
        return produto;
    }

    private Pedido criarPedidoComUmItem(String numero, BigDecimal precoUnitario) {
        Pedido pedido = new Pedido();
        pedido.setNumero(numero);
        pedido.setCliente(new Cliente());
        pedido.setResponsavel(new Funcionario());
        ItemPedido item = new ItemPedido();
        item.setProduto(new Produto());
        item.setQuantidade(1);
        item.setPrecoUnitario(precoUnitario);
        pedido.adicionarItem(item);
        return pedido;
    }

    private Pedido criarPedidoPronto(Long id) {
        return criarPedido(id, "PRONTO");
    }

    private Pedido criarPedido(Long id, String status) {
        Pedido pedido = new Pedido();
        pedido.setId(id);
        pedido.setStatus(status);
        return pedido;
    }

    private ItemPedido criarItemProduto(Produto produto, int quantidade) {
        ItemPedido item = new ItemPedido();
        item.setProduto(produto);
        item.setQuantidade(quantidade);
        item.setPrecoUnitario(BigDecimal.ONE);
        return item;
    }
}

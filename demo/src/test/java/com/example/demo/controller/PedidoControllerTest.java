package com.example.demo.controller;

import com.example.demo.dto.PedidoForm;
import com.example.demo.entity.Cliente;
import com.example.demo.entity.Funcionario;
import com.example.demo.entity.Pedido;
import com.example.demo.entity.Produto;
import com.example.demo.entity.Servico;
import com.example.demo.repository.ClienteRepository;
import com.example.demo.repository.FuncionarioRepository;
import com.example.demo.repository.PedidoRepository;
import com.example.demo.repository.ProdutoRepository;
import com.example.demo.repository.ServicoRepository;
import com.example.demo.service.PedidoService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PedidoControllerTest {

    @Mock
    private PedidoRepository pedidoRepository;
    @Mock
    private ClienteRepository clienteRepository;
    @Mock
    private FuncionarioRepository funcionarioRepository;
    @Mock
    private ProdutoRepository produtoRepository;
    @Mock
    private ServicoRepository servicoRepository;
    @Mock
    private PedidoService pedidoService;

    @InjectMocks
    private PedidoController pedidoController;

    @Test
    void listarAgrupaContadoresPorStatus() {
        Pedido p1 = new Pedido();
        p1.setStatus("ABERTO");
        Pedido p2 = new Pedido();
        p2.setStatus("EM PRODUÇÃO");
        Pedido p3 = new Pedido();
        p3.setStatus("PRONTO");
        Pedido p4 = new Pedido();
        p4.setStatus("ENTREGUE");

        when(pedidoRepository.findAllByOrderByDataDesc()).thenReturn(List.of(p1, p2, p3, p4));
        when(clienteRepository.findAll()).thenReturn(List.of());
        when(funcionarioRepository.findAll()).thenReturn(List.of());
        when(produtoRepository.findByAtivoTrue()).thenReturn(List.of());
        when(servicoRepository.findAll()).thenReturn(List.of());

        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("pedidos", pedidoController.listar(model));

        assertEquals(4, model.getAttribute("totalPedidos"));
        assertEquals(1L, model.getAttribute("pedidosAbertos"));
        assertEquals(1L, model.getAttribute("pedidosEmProducao"));
        assertEquals(1L, model.getAttribute("pedidosProntos"));
        assertEquals(1L, model.getAttribute("pedidosEntregues"));
    }

    @Test
    void salvarMontaPedidoComProdutoEServicoUsandoPrecosDoCadastro() {
        Cliente cliente = new Cliente();
        cliente.setId(1L);
        Funcionario funcionario = new Funcionario();
        funcionario.setId(2L);
        Produto produto = new Produto();
        produto.setId(10L);
        produto.setPreco(new BigDecimal("25.00"));
        Servico servico = new Servico();
        servico.setId(20L);
        servico.setPreco(new BigDecimal("50.00"));

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(funcionarioRepository.findById(2L)).thenReturn(Optional.of(funcionario));
        when(produtoRepository.findById(10L)).thenReturn(Optional.of(produto));
        when(servicoRepository.findById(20L)).thenReturn(Optional.of(servico));

        PedidoForm.ItemPedidoForm itemProd = new PedidoForm.ItemPedidoForm();
        itemProd.setTipo("PRODUTO");
        itemProd.setReferenciaId(10L);
        itemProd.setQuantidade(2);

        PedidoForm.ItemPedidoForm itemServ = new PedidoForm.ItemPedidoForm();
        itemServ.setTipo("SERVICO");
        itemServ.setReferenciaId(20L);
        itemServ.setQuantidade(1);

        PedidoForm form = new PedidoForm();
        form.setNumero("PED-100");
        form.setClienteId(1L);
        form.setResponsavelId(2L);
        form.setItens(List.of(itemProd, itemServ));

        String view = pedidoController.salvar(form, new ExtendedModelMap());

        assertEquals("redirect:/pedidos", view);
        ArgumentCaptor<Pedido> captor = ArgumentCaptor.forClass(Pedido.class);
        verify(pedidoService).criarPedido(captor.capture());
        Pedido salvo = captor.getValue();
        assertEquals("PED-100", salvo.getNumero());
        assertEquals("ABERTO", salvo.getStatus());
        assertEquals(2, salvo.getItens().size());
        assertEquals(new BigDecimal("25.00"), salvo.getItens().get(0).getPrecoUnitario());
        assertEquals(new BigDecimal("50.00"), salvo.getItens().get(1).getPrecoUnitario());
    }

    @Test
    void avancarEEntregarDefinemMensagensDeSucessoOuErro() {
        RedirectAttributesModelMap redirectOk = new RedirectAttributesModelMap();
        assertEquals("redirect:/pedidos", pedidoController.avancar(1L, redirectOk));
        assertEquals("Status do pedido atualizado com sucesso.",
                redirectOk.getFlashAttributes().get("sucesso"));

        when(pedidoService.entregarPedido(2L))
                .thenThrow(new IllegalArgumentException("Estoque insuficiente"));
        RedirectAttributesModelMap redirectErro = new RedirectAttributesModelMap();
        assertEquals("redirect:/pedidos", pedidoController.entregar(2L, redirectErro));
        assertEquals("Estoque insuficiente", redirectErro.getFlashAttributes().get("erro"));
    }

    @Test
    void salvarSemClienteRetornaTelaComErro() {
        when(pedidoRepository.findAllByOrderByDataDesc()).thenReturn(List.of());
        when(clienteRepository.findAll()).thenReturn(List.of());
        when(funcionarioRepository.findAll()).thenReturn(List.of());
        when(produtoRepository.findByAtivoTrue()).thenReturn(List.of());
        when(servicoRepository.findAll()).thenReturn(List.of());

        ExtendedModelMap model = new ExtendedModelMap();
        PedidoForm form = new PedidoForm();
        form.setNumero("PED-101");

        assertEquals("pedidos", pedidoController.salvar(form, model));
        assertEquals("Selecione um cliente.", model.getAttribute("erro"));
    }
}

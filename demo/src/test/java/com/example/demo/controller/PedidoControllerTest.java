package com.example.demo.controller;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;
<<<<<<< HEAD
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
=======

import com.example.demo.dto.PedidoForm;
import com.example.demo.entity.Cliente;
import com.example.demo.entity.Funcionario;
import com.example.demo.entity.Pedido;
import com.example.demo.repository.ClienteRepository;
import com.example.demo.repository.FuncionarioRepository;
import com.example.demo.repository.PedidoRepository;
import com.example.demo.repository.ProdutoRepository;
import com.example.demo.repository.ServicoRepository;
import com.example.demo.service.PedidoService;
>>>>>>> ad320e2 (Atualização do módulo financeiro e implementação da ordem de serviço)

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
	private PedidoController controller;

	@Test
	void transfereDescontoDoFormularioParaPedido() {
		Cliente cliente = new Cliente();
		Funcionario funcionario = new Funcionario();
		when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
		when(funcionarioRepository.findById(2L)).thenReturn(Optional.of(funcionario));
		when(pedidoService.criarPedido(any(Pedido.class)))
				.thenAnswer(invocacao -> {
					Pedido pedido = invocacao.getArgument(0);
					pedido.setId(12L);
					return pedido;
				});

		PedidoForm formulario = new PedidoForm();
		formulario.setNumero("PED-DESCONTO-CONTROLLER");
		formulario.setClienteId(1L);
		formulario.setResponsavelId(2L);
		formulario.setDesconto(new java.math.BigDecimal("5.00"));

		String view = controller.salvar(formulario, new ExtendedModelMap());

		assertEquals("redirect:/pedidos/12/os", view);
		ArgumentCaptor<Pedido> pedidoCaptor = ArgumentCaptor.forClass(Pedido.class);
		verify(pedidoService).criarPedido(pedidoCaptor.capture());
		assertEquals(new java.math.BigDecimal("5.00"), pedidoCaptor.getValue().getDesconto());
	}
}

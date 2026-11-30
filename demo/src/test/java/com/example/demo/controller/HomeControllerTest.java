package com.example.demo.controller;

import com.example.demo.repository.ClienteRepository;
import com.example.demo.repository.PedidoRepository;
import com.example.demo.repository.ProdutoRepository;
import com.example.demo.repository.ServicoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HomeControllerTest {

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private ServicoRepository servicoRepository;

    @Mock
    private PedidoRepository pedidoRepository;

    @InjectMocks
    private HomeController homeController;

    @Test
    void preencheTodosOsIndicadoresDoPainelInicial() {
        when(clienteRepository.count()).thenReturn(12L);
        when(produtoRepository.countByAtivoTrue()).thenReturn(8L);
        when(servicoRepository.count()).thenReturn(4L);
        when(pedidoRepository.count()).thenReturn(19L);

        ExtendedModelMap model = new ExtendedModelMap();
        String view = homeController.index(model);

        assertEquals("index", view);
        assertEquals(12L, model.getAttribute("totalClientes"));
        assertEquals(8L, model.getAttribute("totalProdutos"));
        assertEquals(4L, model.getAttribute("totalServicos"));
        assertEquals(19L, model.getAttribute("totalPedidos"));
    }
}

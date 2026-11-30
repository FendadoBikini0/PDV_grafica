package com.example.demo.controller;

import com.example.demo.entity.Produto;
import com.example.demo.repository.ProdutoRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EstoqueControllerTest {

    @Mock
    private ProdutoRepository produtoRepository;

    @InjectMocks
    private EstoqueController estoqueController;

    @Test
    void calculaIndicadoresSemDuplicarProdutosZeradosEmEstoqueBaixo() {
        Produto disponivel = produtoComEstoque(10);
        Produto baixoLimite = produtoComEstoque(5);
        Produto baixoUm = produtoComEstoque(1);
        Produto zerado = produtoComEstoque(0);
        Produto nulo = produtoComEstoque(null);

        when(produtoRepository.findByAtivoTrue())
                .thenReturn(List.of(disponivel, baixoLimite, baixoUm, zerado, nulo));

        ExtendedModelMap model = new ExtendedModelMap();
        String view = estoqueController.listar(model);

        assertEquals("estoque", view);
        assertEquals(5, model.getAttribute("totalProdutos"));
        assertEquals(2L, model.getAttribute("estoqueBaixo"));
        assertEquals(2L, model.getAttribute("semEstoque"));
    }

    private Produto produtoComEstoque(Integer estoque) {
        Produto produto = new Produto();
        produto.setEstoque(estoque);
        return produto;
    }
}

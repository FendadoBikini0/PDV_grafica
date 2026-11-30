package com.example.demo.controller;

import com.example.demo.entity.Servico;
import com.example.demo.repository.ServicoRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicoControllerTest {

    @Mock
    private ServicoRepository servicoRepository;

    @InjectMocks
    private ServicoController servicoController;

    @Test
    void listarSemEdicaoPreparaNovoServico() {
        when(servicoRepository.findAll()).thenReturn(List.of());
        ExtendedModelMap model = new ExtendedModelMap();

        assertEquals("servicos", servicoController.listar(null, model));
        assertEquals(List.of(), model.getAttribute("servicos"));
    }

    @Test
    void listarParaEdicaoInexistenteRetorna404() {
        when(servicoRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> servicoController.listar(99L, new ExtendedModelMap()));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void salvarServicoValidoNormalizaESalva() {
        Servico servico = new Servico();
        servico.setTipo("  Impressão Digital  ");
        servico.setPreco(new BigDecimal("45.00"));
        servico.setDescricao("  Papel couchê  ");

        String view = servicoController.salvar(servico, new ExtendedModelMap());

        assertEquals("redirect:/servicos", view);
        assertEquals("Impressão Digital", servico.getTipo());
        assertEquals("Papel couchê", servico.getDescricao());
        verify(servicoRepository).save(servico);
    }

    @Test
    void rejeitaServicoComCamposObrigatoriosAusentesOuPrecoNegativo() {
        when(servicoRepository.findAll()).thenReturn(List.of());

        Servico semTipo = new Servico();
        semTipo.setTipo("  ");
        semTipo.setPreco(BigDecimal.TEN);
        ExtendedModelMap model1 = new ExtendedModelMap();
        assertEquals("servicos", servicoController.salvar(semTipo, model1));
        assertEquals("Preencha o tipo e o preço do serviço.", model1.getAttribute("erro"));

        Servico precoNegativo = new Servico();
        precoNegativo.setTipo("Banner");
        precoNegativo.setPreco(new BigDecimal("-1.00"));
        ExtendedModelMap model2 = new ExtendedModelMap();
        assertEquals("servicos", servicoController.salvar(precoNegativo, model2));
        assertEquals("O preço não pode ser negativo.", model2.getAttribute("erro"));

        verify(servicoRepository, never()).save(any());
    }
}

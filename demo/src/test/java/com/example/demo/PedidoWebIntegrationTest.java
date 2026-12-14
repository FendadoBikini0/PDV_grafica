package com.example.demo;

import com.example.demo.entity.Cliente;
import com.example.demo.entity.Funcionario;
import com.example.demo.entity.ItemPedido;
import com.example.demo.entity.Pedido;
import com.example.demo.entity.Produto;
import com.example.demo.entity.Servico;
import com.example.demo.repository.ClienteRepository;
import com.example.demo.repository.FuncionarioRepository;
import com.example.demo.repository.PedidoRepository;
import com.example.demo.repository.ProdutoRepository;
import com.example.demo.repository.ServicoRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = "spring.jpa.open-in-view=false")
@ActiveProfiles("test")
class PedidoWebIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private FuncionarioRepository funcionarioRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private ServicoRepository servicoRepository;

    private MockMvc mockMvc;
    private Long pedidoId;
    private Long clienteId;
    private Long funcionarioId;
    private Long produtoId;
    private Long servicoId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        Cliente cliente = new Cliente();
        cliente.setNome("Cliente OS Teste");
        cliente.setEmail("cliente-os@example.com");
        cliente = clienteRepository.save(cliente);
        clienteId = cliente.getId();

        Funcionario funcionario = new Funcionario();
        funcionario.setNome("Responsavel OS Teste");
        funcionario.setEmail("resp-os@example.com");
        funcionario = funcionarioRepository.save(funcionario);
        funcionarioId = funcionario.getId();

        Produto produto = new Produto();
        produto.setNome("Cartao de Visita");
        produto.setCodigo("PRD-OS-01");
        produto.setPreco(new BigDecimal("40.00"));
        produto.setEstoque(20);
        produto.setAtivo(true);
        produto = produtoRepository.save(produto);
        produtoId = produto.getId();

        Servico servico = new Servico();
        servico.setTipo("Arte Final");
        servico.setPreco(new BigDecimal("60.00"));
        servico = servicoRepository.save(servico);
        servicoId = servico.getId();

        Pedido pedido = new Pedido();
        pedido.setNumero("PED-OS-INT-01");
        pedido.setData(LocalDateTime.of(2026, 12, 14, 11, 30));
        pedido.setStatus("ABERTO");
        pedido.setCliente(cliente);
        pedido.setResponsavel(funcionario);
        pedido.setDesconto(new BigDecimal("10.00"));

        ItemPedido itemProduto = new ItemPedido();
        itemProduto.setProduto(produto);
        itemProduto.setQuantidade(2);
        itemProduto.setPrecoUnitario(produto.getPreco());
        pedido.adicionarItem(itemProduto);

        ItemPedido itemServico = new ItemPedido();
        itemServico.setServico(servico);
        itemServico.setQuantidade(1);
        itemServico.setPrecoUnitario(servico.getPreco());
        pedido.adicionarItem(itemServico);

        pedido.calcularTotal();
        pedidoId = pedidoRepository.save(pedido).getId();
    }

    @AfterEach
    void tearDown() {
        if (pedidoId != null) {
            pedidoRepository.deleteById(pedidoId);
        }
        if (produtoId != null) {
            produtoRepository.deleteById(produtoId);
        }
        if (servicoId != null) {
            servicoRepository.deleteById(servicoId);
        }
        if (clienteId != null) {
            clienteRepository.deleteById(clienteId);
        }
        if (funcionarioId != null) {
            funcionarioRepository.deleteById(funcionarioId);
        }
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRADOR")
    void renderizaListaOrdemServicoEEdicaoComOpenInViewDesativado() throws Exception {
        mockMvc.perform(get("/pedidos"))
                .andExpect(status().isOk())
                .andExpect(view().name("pedidos"))
                .andExpect(content().string(containsString("PED-OS-INT-01")))
                .andExpect(content().string(containsString("Cliente OS Teste")));

        mockMvc.perform(get("/pedidos/{id}/os", pedidoId))
                .andExpect(status().isOk())
                .andExpect(view().name("ordem-servico"))
                .andExpect(content().string(containsString("PED-OS-INT-01")))
                .andExpect(content().string(containsString("14/12/2026 11:30")))
                .andExpect(content().string(containsString("Cliente OS Teste")))
                .andExpect(content().string(containsString("Responsavel OS Teste")))
                .andExpect(content().string(containsString("Cartao de Visita")))
                .andExpect(content().string(containsString("Arte Final")));

        mockMvc.perform(get("/pedidos").param("editar", String.valueOf(pedidoId)))
                .andExpect(status().isOk())
                .andExpect(view().name("pedidos"))
                .andExpect(content().string(containsString("Editar pedido")))
                .andExpect(content().string(containsString("PED-OS-INT-01")));
    }
}

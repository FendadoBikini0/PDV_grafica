package com.example.demo.controller;

import com.example.demo.entity.ItemPedido;
import com.example.demo.entity.Pedido;
import com.example.demo.dto.PedidoForm;
import com.example.demo.repository.ClienteRepository;
import com.example.demo.repository.FuncionarioRepository;
import com.example.demo.repository.PedidoRepository;
import com.example.demo.repository.ProdutoRepository;
import com.example.demo.repository.ServicoRepository;
import com.example.demo.service.PedidoService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/pedidos")
public class PedidoController {

    private final PedidoRepository pedidoRepository;
    private final ClienteRepository clienteRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final ProdutoRepository produtoRepository;
    private final ServicoRepository servicoRepository;
    private final PedidoService pedidoService;

    public PedidoController(
            PedidoRepository pedidoRepository,
            ClienteRepository clienteRepository,
            FuncionarioRepository funcionarioRepository,
            ProdutoRepository produtoRepository,
            ServicoRepository servicoRepository,
            PedidoService pedidoService) {
        this.pedidoRepository = pedidoRepository;
        this.clienteRepository = clienteRepository;
        this.funcionarioRepository = funcionarioRepository;
        this.produtoRepository = produtoRepository;
        this.servicoRepository = servicoRepository;
        this.pedidoService = pedidoService;
    }

    @GetMapping
    public String listar(
            @RequestParam(required = false) Long editar,
            Model model,
            RedirectAttributes redirectAttributes) {

        PedidoForm pedidoForm = new PedidoForm();

        if (editar != null) {
            Pedido pedido = pedidoRepository.findById(editar)
                    .orElse(null);

            if (pedido == null) {
                redirectAttributes.addFlashAttribute(
                        "erro", "Pedido não encontrado.");
                return "redirect:/pedidos";
            }

            if ("ENTREGUE".equalsIgnoreCase(pedido.getStatus())) {
                redirectAttributes.addFlashAttribute(
                        "erro", "Pedidos entregues não podem ser editados.");
                return "redirect:/pedidos";
            }

            if (pedido.getPagamentos() != null
                    && !pedido.getPagamentos().isEmpty()) {
                redirectAttributes.addFlashAttribute(
                        "erro",
                        "Pedidos com pagamentos vinculados não podem ser editados.");
                return "redirect:/pedidos";
            }

            pedidoForm.setId(pedido.getId());
            pedidoForm.setNumero(pedido.getNumero());
            pedidoForm.setClienteId(pedido.getCliente().getId());
            pedidoForm.setResponsavelId(pedido.getResponsavel().getId());
            pedidoForm.setDesconto(pedido.getDesconto());

            for (ItemPedido item : pedido.getItens()) {
                PedidoForm.ItemPedidoForm itemForm =
                        new PedidoForm.ItemPedidoForm();

                if (item.getProduto() != null) {
                    itemForm.setTipo("PRODUTO");
                    itemForm.setReferenciaId(item.getProduto().getId());
                } else if (item.getServico() != null) {
                    itemForm.setTipo("SERVICO");
                    itemForm.setReferenciaId(item.getServico().getId());
                }

                itemForm.setQuantidade(item.getQuantidade());
                pedidoForm.getItens().add(itemForm);
            }
        }

        prepararModelo(model, pedidoForm);
        return "pedidos";
    }

    @PostMapping("/salvar")
    public String salvar(@ModelAttribute("pedidoForm") PedidoForm pedidoForm, Model model) {
        try {
            if (pedidoForm.getClienteId() == null) {
                throw new IllegalArgumentException("Selecione um cliente.");
            }
            if (pedidoForm.getResponsavelId() == null) {
                throw new IllegalArgumentException("Selecione o funcionário responsável.");
            }

            Pedido pedido = new Pedido();
            pedido.setId(pedidoForm.getId());
            pedido.setNumero(pedidoForm.getNumero());
            pedido.setCliente(clienteRepository.findById(pedidoForm.getClienteId())
                    .orElseThrow(() -> new IllegalArgumentException("Cliente não encontrado.")));
            pedido.setResponsavel(funcionarioRepository.findById(pedidoForm.getResponsavelId())
                    .orElseThrow(() -> new IllegalArgumentException("Funcionário não encontrado.")));
            pedido.setData(LocalDateTime.now());
            pedido.setStatus("ABERTO");
            pedido.setDesconto(pedidoForm.getDesconto());

            if (pedidoForm.getItens() != null) {
                for (PedidoForm.ItemPedidoForm itemForm : pedidoForm.getItens()) {
                    if (itemForm == null) {
                        throw new IllegalArgumentException("Os dados do item são inválidos.");
                    }

                    if (itemForm.getTipo() == null
                            && itemForm.getReferenciaId() == null
                            && itemForm.getQuantidade() == null) {
                        continue;
                    }

                    if (itemForm.getTipo() == null || itemForm.getReferenciaId() == null) {
                        throw new IllegalArgumentException(
                                "Selecione um produto ou serviço para cada item."
                        );
                    }

                    ItemPedido item = new ItemPedido();
                    item.setQuantidade(itemForm.getQuantidade());

                    switch (itemForm.getTipo().trim().toUpperCase(Locale.ROOT)) {
                        case "PRODUTO" -> {
                            var produto = produtoRepository.findById(itemForm.getReferenciaId())
                                    .orElseThrow(() -> new IllegalArgumentException("Produto não encontrado."));
                            item.setProduto(produto);
                            item.setPrecoUnitario(produto.getPreco());
                        }
                        case "SERVICO" -> {
                            var servico = servicoRepository.findById(itemForm.getReferenciaId())
                                    .orElseThrow(() -> new IllegalArgumentException("Serviço não encontrado."));
                            item.setServico(servico);
                            item.setPrecoUnitario(servico.getPreco());
                        }
                        default -> throw new IllegalArgumentException(
                                "O tipo do item deve ser produto ou serviço."
                        );
                    }

                    pedido.adicionarItem(item);
                }
            }

            if (pedidoForm.getId() == null) {
                Pedido pedidoSalvo = pedidoService.criarPedido(pedido);

                return "redirect:/pedidos/"
                        + pedidoSalvo.getId() + "/os";
            }

            pedidoService.atualizarPedido(pedidoForm.getId(), pedido);
            return "redirect:/pedidos";
        } catch (IllegalArgumentException exception) {
            prepararModelo(model, pedidoForm);
            model.addAttribute("erro", exception.getMessage());
            return "pedidos";
        }
    }

    @GetMapping("/{id}/os")
    public String visualizarOrdemServico(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {

        Pedido pedido = pedidoRepository.findById(id)
                .orElse(null);

        if (pedido == null) {
            redirectAttributes.addFlashAttribute(
                    "erro", "Pedido não encontrado.");
            return "redirect:/pedidos";
        }

        model.addAttribute("pedido", pedido);
        return "ordem-servico";
    }

    @PostMapping("/{id}/excluir")
    public String excluir(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            pedidoService.excluirPedido(id);
            redirectAttributes.addFlashAttribute(
                    "sucesso", "Pedido excluído com sucesso.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "erro", exception.getMessage());
        }

        return "redirect:/pedidos";
    }

    @PostMapping("/{id}/entregar")
    public String entregar(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            pedidoService.entregarPedido(id);
            redirectAttributes.addFlashAttribute(
                    "sucesso", "Pedido entregue com sucesso.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "erro", exception.getMessage());
        }

        return "redirect:/pedidos";
    }

    @PostMapping("/{id}/avancar")
    public String avancar(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            pedidoService.avancarPedido(id);
            redirectAttributes.addFlashAttribute(
                    "sucesso", "Status do pedido atualizado com sucesso.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "erro", exception.getMessage());
        }

        return "redirect:/pedidos";
    }

    private void prepararModelo(Model model, PedidoForm pedidoForm) {
        List<Pedido> pedidos = pedidoRepository.findAllByOrderByDataDesc();
        model.addAttribute("pedidoForm", pedidoForm);
        model.addAttribute("pedidos", pedidos);
        model.addAttribute("totalPedidos", pedidos.size());
        model.addAttribute("pedidosAbertos", contarStatus(pedidos, "ABERTO"));
        model.addAttribute("pedidosEmProducao", contarStatus(pedidos, "EM PRODUÇÃO"));
        model.addAttribute("pedidosProntos", contarStatus(pedidos, "PRONTO"));
        model.addAttribute("pedidosEntregues", contarStatus(pedidos, "ENTREGUE"));
        model.addAttribute("clientes", clienteRepository.findAll());
        model.addAttribute("funcionarios", funcionarioRepository.findAll());
        model.addAttribute("produtos", produtoRepository.findByAtivoTrue());
        model.addAttribute("servicos", servicoRepository.findAll());
    }

    private long contarStatus(List<Pedido> pedidos, String status) {
        return pedidos.stream()
                .filter(pedido -> pedido.getStatus() != null
                        && pedido.getStatus().equalsIgnoreCase(status))
                .count();
    }
}

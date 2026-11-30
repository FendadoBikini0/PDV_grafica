package com.example.demo.controller;

import com.example.demo.repository.ClienteRepository;
import com.example.demo.repository.PedidoRepository;
import com.example.demo.repository.ProdutoRepository;
import com.example.demo.repository.ServicoRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final ClienteRepository clienteRepository;
    private final ProdutoRepository produtoRepository;
    private final ServicoRepository servicoRepository;
    private final PedidoRepository pedidoRepository;

    public HomeController(
            ClienteRepository clienteRepository,
            ProdutoRepository produtoRepository,
            ServicoRepository servicoRepository,
            PedidoRepository pedidoRepository) {
        this.clienteRepository = clienteRepository;
        this.produtoRepository = produtoRepository;
        this.servicoRepository = servicoRepository;
        this.pedidoRepository = pedidoRepository;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("totalClientes", clienteRepository.count());
        model.addAttribute("totalProdutos", produtoRepository.countByAtivoTrue());
        model.addAttribute("totalServicos", servicoRepository.count());
        model.addAttribute("totalPedidos", pedidoRepository.count());
        return "index";
    }
}

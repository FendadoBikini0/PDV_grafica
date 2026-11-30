package com.example.demo.controller;

import com.example.demo.entity.Cliente;
import com.example.demo.repository.ClienteRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ClienteController {

    private final ClienteRepository clienteRepository;

    public ClienteController(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @GetMapping("/clientes")
    public String listar(@RequestParam(required = false) Long editar, Model model) {
        Cliente cliente = editar == null
                ? new Cliente()
                : clienteRepository.findById(editar)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado"));

        model.addAttribute("clientes", clienteRepository.findAll());
        model.addAttribute("cliente", cliente);
        return "clientes";
    }

    @PostMapping("/clientes/salvar")
    public String salvar(@ModelAttribute("cliente") Cliente cliente, Model model) {
        if (cliente.getNome() == null || cliente.getNome().isBlank()
                || cliente.getEmail() == null || cliente.getEmail().isBlank()) {
            model.addAttribute("clientes", clienteRepository.findAll());
            model.addAttribute("erro", "Preencha o nome e o e-mail do cliente.");
            return "clientes";
        }

        String emailTrimmed = cliente.getEmail().trim();
        if (!emailTrimmed.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            model.addAttribute("clientes", clienteRepository.findAll());
            model.addAttribute("erro", "Informe um e-mail válido.");
            return "clientes";
        }

        cliente.setNome(cliente.getNome().trim());
        cliente.setEmail(emailTrimmed);
        if (cliente.getNumero() != null) {
            cliente.setNumero(cliente.getNumero().trim());
        }
        clienteRepository.save(cliente);
        return "redirect:/clientes";
    }

    @PostMapping("/clientes/excluir")
    public String excluir(
            @RequestParam Long id,
            RedirectAttributes redirectAttributes) {

        if (!clienteRepository.existsById(id)) {
            redirectAttributes.addFlashAttribute(
                    "erro", "Cliente não encontrado.");
            return "redirect:/clientes";
        }

        try {
            clienteRepository.deleteById(id);
            redirectAttributes.addFlashAttribute(
                    "sucesso", "Cliente excluído com sucesso.");
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute(
                    "erro", "Não foi possível excluir este cliente, "
                            + "pois existem registros vinculados a ele.");
        }

        return "redirect:/clientes";
    }
}

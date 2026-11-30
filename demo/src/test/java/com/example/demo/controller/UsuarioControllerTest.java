package com.example.demo.controller;

import com.example.demo.dto.UsuarioForm;
import com.example.demo.entity.Perfil;
import com.example.demo.repository.FuncionarioRepository;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.service.UsuarioService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioControllerTest {

    @Mock
    private UsuarioService usuarioService;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private FuncionarioRepository funcionarioRepository;

    @InjectMocks
    private UsuarioController usuarioController;

    @Test
    void listarCarregaUsuariosEFuncionariosDisponiveis() {
        when(usuarioRepository.findAll()).thenReturn(List.of());
        when(funcionarioRepository.findSemUsuario()).thenReturn(List.of());

        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("usuarios", usuarioController.listar(model));

        verify(funcionarioRepository).findSemUsuario();
        assertEquals(List.of(), model.getAttribute("usuarios"));
    }

    @Test
    void salvarValidoRedirecionaComMensagemDeSucesso() {
        UsuarioForm form = new UsuarioForm();
        form.setLogin("operador");
        form.setSenha("senha1234");
        form.setFuncionarioId(3L);
        form.setPerfil(Perfil.ATENDENTE);

        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();
        String view = usuarioController.salvar(form, new ExtendedModelMap(), redirect);

        assertEquals("redirect:/usuarios", view);
        assertEquals("Usuário cadastrado com sucesso.",
                redirect.getFlashAttributes().get("sucesso"));
        verify(usuarioService).cadastrar("operador", "senha1234", 3L, Perfil.ATENDENTE);
    }

    @Test
    void salvarInvalidoRetornaTelaComMensagemDeErro() {
        UsuarioForm form = new UsuarioForm();
        form.setLogin("duplicado");
        when(usuarioService.cadastrar("duplicado", null, null, null))
                .thenThrow(new IllegalArgumentException("Esse login já está cadastrado."));
        when(usuarioRepository.findAll()).thenReturn(List.of());
        when(funcionarioRepository.findSemUsuario()).thenReturn(List.of());

        ExtendedModelMap model = new ExtendedModelMap();
        String view = usuarioController.salvar(form, model, new RedirectAttributesModelMap());

        assertEquals("usuarios", view);
        assertEquals("Esse login já está cadastrado.", model.getAttribute("erro"));
    }
}

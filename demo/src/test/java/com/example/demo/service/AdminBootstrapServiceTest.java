package com.example.demo.service;

import com.example.demo.entity.Funcionario;
import com.example.demo.entity.Perfil;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.FuncionarioRepository;
import com.example.demo.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapServiceTest {

    @Mock
    private FuncionarioRepository funcionarioRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AdminBootstrapService adminBootstrapService;

    @Test
    void criaPrimeiroAdministradorQuandoNaoExistemUsuarios() {
        when(usuarioRepository.count()).thenReturn(0L);
        when(passwordEncoder.encode("senhaForte123")).thenReturn("$2a$encoded");
        when(funcionarioRepository.save(any(Funcionario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        adminBootstrapService.criarAdministrador(
                "  admin  ", "senhaForte123", "  Admin Geral  ", "  admin@digitalvx.com  ");

        ArgumentCaptor<Funcionario> funcCaptor = ArgumentCaptor.forClass(Funcionario.class);
        verify(funcionarioRepository).save(funcCaptor.capture());
        assertEquals("Admin Geral", funcCaptor.getValue().getNome());
        assertEquals("admin@digitalvx.com", funcCaptor.getValue().getEmail());

        ArgumentCaptor<Usuario> userCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(userCaptor.capture());
        assertEquals("admin", userCaptor.getValue().getLogin());
        assertEquals("$2a$encoded", userCaptor.getValue().getSenha());
        assertEquals(Perfil.ADMINISTRADOR, userCaptor.getValue().getPerfil());
        assertSame(funcCaptor.getValue(), userCaptor.getValue().getFuncionario());
    }

    @Test
    void naoCriaAdministradorQuandoJaExisteUsuario() {
        when(usuarioRepository.count()).thenReturn(1L);

        adminBootstrapService.criarAdministrador(
                "admin", "senhaForte123", "Admin", "admin@digitalvx.com");

        verify(funcionarioRepository, never()).save(any());
        verify(usuarioRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void ignoraQuandoAlgumParametroObrigatorioEstaEmBranco() {
        adminBootstrapService.criarAdministrador("  ", "senhaForte123", "Admin", "admin@digitalvx.com");
        adminBootstrapService.criarAdministrador("admin", "", "Admin", "admin@digitalvx.com");

        verifyNoInteractions(usuarioRepository, funcionarioRepository, passwordEncoder);
    }
}

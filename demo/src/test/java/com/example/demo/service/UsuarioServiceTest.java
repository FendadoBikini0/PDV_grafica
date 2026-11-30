package com.example.demo.service;

import com.example.demo.entity.Funcionario;
import com.example.demo.entity.Perfil;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.FuncionarioRepository;
import com.example.demo.repository.UsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private FuncionarioRepository funcionarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioService usuarioService;

    @Test
    void cadastraUsuarioComSenhaCriptografadaELoginNormalizado() {
        Funcionario funcionario = new Funcionario();
        funcionario.setId(5L);
        funcionario.setNome("Ana");
        funcionario.setEmail("ana@digitalvx.com");

        when(usuarioRepository.existsByLogin("ana")).thenReturn(false);
        when(usuarioRepository.existsByFuncionarioId(5L)).thenReturn(false);
        when(funcionarioRepository.findById(5L)).thenReturn(Optional.of(funcionario));
        when(passwordEncoder.encode("senha1234")).thenReturn("$2a$hash");
        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Usuario salvo = usuarioService.cadastrar("  ana  ", "senha1234", 5L, Perfil.ATENDENTE);

        assertEquals("ana", salvo.getLogin());
        assertEquals("$2a$hash", salvo.getSenha());
        assertEquals(Perfil.ATENDENTE, salvo.getPerfil());
        assertSame(funcionario, salvo.getFuncionario());
        verify(usuarioRepository).save(salvo);
    }

    @Test
    void rejeitaLoginObrigatorioOuDuplicado() {
        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.cadastrar("   ", "senha1234", 1L, Perfil.ATENDENTE));

        when(usuarioRepository.existsByLogin("admin")).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.cadastrar("admin", "senha1234", 1L, Perfil.ADMINISTRADOR));

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void rejeitaSenhaMenorQueOitoCaracteres() {
        when(usuarioRepository.existsByLogin("joao")).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.cadastrar("joao", "1234567", 1L, Perfil.ATENDENTE));
        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.cadastrar("joao", null, 1L, Perfil.ATENDENTE));

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void rejeitaFuncionarioOuPerfilAusenteOuVinculado() {
        when(usuarioRepository.existsByLogin("maria")).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.cadastrar("maria", "senha1234", null, Perfil.ATENDENTE));
        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.cadastrar("maria", "senha1234", 1L, null));

        when(usuarioRepository.existsByFuncionarioId(1L)).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.cadastrar("maria", "senha1234", 1L, Perfil.ATENDENTE));

        when(usuarioRepository.existsByFuncionarioId(2L)).thenReturn(false);
        when(funcionarioRepository.findById(2L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.cadastrar("maria", "senha1234", 2L, Perfil.ATENDENTE));

        verify(usuarioRepository, never()).save(any());
    }
}

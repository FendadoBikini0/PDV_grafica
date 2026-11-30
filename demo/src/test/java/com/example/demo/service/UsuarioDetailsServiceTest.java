package com.example.demo.service;

import com.example.demo.entity.Perfil;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.UsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioDetailsServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private UsuarioDetailsService usuarioDetailsService;

    @Test
    void carregaUsuarioComRoleDoPerfil() {
        Usuario usuario = new Usuario();
        usuario.setLogin("admin");
        usuario.setSenha("$2a$hash");
        usuario.setPerfil(Perfil.ADMINISTRADOR);

        when(usuarioRepository.findByLogin("admin")).thenReturn(Optional.of(usuario));

        UserDetails details = usuarioDetailsService.loadUserByUsername("admin");

        assertEquals("admin", details.getUsername());
        assertEquals("$2a$hash", details.getPassword());
        assertTrue(details.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMINISTRADOR".equals(a.getAuthority())));
    }

    @Test
    void lancaExcecaoQuandoUsuarioNaoExiste() {
        when(usuarioRepository.findByLogin("desconhecido")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> usuarioDetailsService.loadUserByUsername("desconhecido"));
    }
}

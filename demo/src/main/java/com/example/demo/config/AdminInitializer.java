package com.example.demo.config;

import com.example.demo.service.AdminBootstrapService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
public class AdminInitializer {

    @Bean
    CommandLineRunner inicializarAdministrador(
            AdminBootstrapService adminBootstrapService,
            Environment environment) {

        return args -> {
            String login = environment.getProperty("ADMIN_LOGIN");
            String senha = environment.getProperty("ADMIN_PASSWORD");
            String nome = environment.getProperty("ADMIN_NOME");
            String email = environment.getProperty("ADMIN_EMAIL");

            if (isBlank(login) || isBlank(senha)
                    || isBlank(nome) || isBlank(email)) {
                return;
            }

            adminBootstrapService.criarAdministrador(
                    login.trim(), senha, nome.trim(), email.trim()
            );
        };
    }

    private static boolean isBlank(String valor) {
        return valor == null || valor.isBlank();
    }
}

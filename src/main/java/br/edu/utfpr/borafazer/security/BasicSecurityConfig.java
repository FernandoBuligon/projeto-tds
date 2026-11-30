package br.edu.utfpr.borafazer.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/** Ativada com o profile basic-security: email e senha enviados em cada requisição (HTTP Basic). */
@Configuration
@Profile("basic-security")
public class BasicSecurityConfig {

    @Bean
    public SecurityFilterChain basicSecurityFilterChain(HttpSecurity http) throws Exception {
        return SegurancaConfig.regrasComuns(http).httpBasic(Customizer.withDefaults()).build();
    }
}

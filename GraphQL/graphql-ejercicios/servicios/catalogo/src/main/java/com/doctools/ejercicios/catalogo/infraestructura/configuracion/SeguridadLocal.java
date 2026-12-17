package com.doctools.ejercicios.catalogo.infraestructura.configuracion;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.firewall.StrictHttpFirewall;

/** HTTP Basic para laboratorio local. Los permisos de escritura se deciden por resolver. */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
class SeguridadLocal {
    /** Conserva los métodos estándar y añade el método HTTP QUERY de solo lectura. */
    @Bean
    StrictHttpFirewall firewallHttp() {
        var firewall = new StrictHttpFirewall();
        firewall.setAllowedHttpMethods(List.of("DELETE", "GET", "HEAD", "OPTIONS", "PATCH", "POST", "PUT", "QUERY"));
        return firewall;
    }

    @Bean
    InMemoryUserDetailsManager administradores(@Value("${ejercicios.admin.usuario}") String usuario,
                                              @Value("${ejercicios.admin.clave}") String clave) {
        var codificador = PasswordEncoderFactories.createDelegatingPasswordEncoder();
        return new InMemoryUserDetailsManager(User.withUsername(usuario)
                .password(codificador.encode(clave)).roles("ADMIN").build());
    }

    @Bean
    SecurityFilterChain cadena(HttpSecurity http) throws Exception {
        return http.sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.ignoringRequestMatchers("/graphql"))
                .authorizeHttpRequests(rutas -> rutas.anyRequest().permitAll())
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}

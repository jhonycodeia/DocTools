package com.doctools.graphql.plataforma.infraestructura.seguridad;

import com.doctools.graphql.plataforma.adaptador.http.DocumentoPersistidoHttpFilter;
import com.doctools.graphql.plataforma.infraestructura.configuracion.PoliticaGraphQl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import tools.jackson.databind.ObjectMapper;

/** Autentica el transporte y habilita las reglas de autorización de cada caso de uso. */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
public class SeguridadGraphQl {

    /** Usuarios del ejemplo. Los nombres y las claves se pueden configurar por entorno. */
    @Bean
    UserDetailsService usuariosDeReferencia(
            @Value("${referencia.seguridad.usuario:cliente}") String cliente,
            @Value("${referencia.seguridad.clave:cliente-local}") String claveCliente,
            @Value("${referencia.seguridad.admin-usuario:admin}") String admin,
            @Value("${referencia.seguridad.admin-clave:admin-local}") String claveAdmin) {
        var encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
        return new InMemoryUserDetailsManager(
                User.withUsername(cliente).password(encoder.encode(claveCliente)).roles("CLIENTE").build(),
                User.withUsername(admin).password(encoder.encode(claveAdmin)).roles("CLIENTE", "ADMIN").build());
    }

    /** Protege las llamadas HTTP y el handshake WebSocket sin guardar sesiones. */
    @Bean
    SecurityFilterChain seguridadSubgrafo(
            HttpSecurity http, PoliticaGraphQl politica, ObjectMapper mapper,
            @Value("${spring.graphql.http.path:/graphql}") String rutaGraphQl) throws Exception {
        return http
                .httpBasic(Customizer.withDefaults())
                .csrf(csrf -> csrf.ignoringRequestMatchers(rutaGraphQl))
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .anyRequest().authenticated())
                .addFilterAfter(new DocumentoPersistidoHttpFilter(rutaGraphQl, politica.bytesMaximosHttp(), mapper),
                        AuthorizationFilter.class)
                .build();
    }
}

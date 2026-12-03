package com.example.compras.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Mono;

@Configuration
public class WebClientConfig {

    // Propaga el Bearer token de la petición actual hacia los otros microservicios
    private ExchangeFilterFunction propagarJwtFilter() {
        return ExchangeFilterFunction.ofRequestProcessor(request -> {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth instanceof JwtAuthenticationToken jwtAuth) {
                String token = jwtAuth.getToken().getTokenValue();
                ClientRequest authorizedRequest = ClientRequest.from(request)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .build();
                return Mono.just(authorizedRequest);
            }
            return Mono.just(request);
        });
    }

    // llama al microservicio de usuarios
    @Bean
    public WebClient usuariosWebClient(@Value("${usuarios.service.url}") String url) {
        return WebClient.builder()
            .baseUrl(url)
            .filter(propagarJwtFilter())
            .build();
    }

    // llama al microservicio de productos
    @Bean
    public WebClient productosWebClient(@Value("${productos.service.url}") String url) {
        return WebClient.builder()
            .baseUrl(url)
            .filter(propagarJwtFilter())
            .build();
    }
}
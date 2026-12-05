package com.example.compras.client;

import java.util.List;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;

import com.example.compras.dto.ItemStockDTO;

import reactor.core.publisher.Mono;

@Component
public class ProductoClient {

    private final WebClient webClient;

    public ProductoClient(@Qualifier("productosWebClient") WebClient webClient) {
        this.webClient = webClient;
    }

    public void descontarStock(List<ItemStockDTO> items) {
        webClient.post()
            .uri("/api/v1/productos/descontar-stock")
            .bodyValue(items)
            .retrieve()
            .onStatus(s -> s.value() == 409, r -> Mono.error(
                new ResponseStatusException(HttpStatus.CONFLICT, "Stock insuficiente para uno o más productos")))
            .onStatus(s -> s.value() == 404, r -> Mono.error(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Uno de los productos ya no existe")))
            .onStatus(s -> s.isError(), r -> Mono.error(
                new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se pudo reservar el stock")))
            .toBodilessEntity()
            .block();
    }

    public void reponerStock(List<ItemStockDTO> items) {
        webClient.post()
            .uri("/api/v1/productos/reponer-stock")
            .bodyValue(items)
            .retrieve()
            .toBodilessEntity()
            .block();
    }
}
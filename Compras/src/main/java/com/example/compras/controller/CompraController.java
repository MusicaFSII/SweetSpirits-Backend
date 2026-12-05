package com.example.compras.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import com.example.compras.model.Compra;
import com.example.compras.service.CompraService;

import io.swagger.v3.oas.annotations.responses.ApiResponse;

@RestController
@RequestMapping("/api/v1/compras")
public class CompraController {

    private final CompraService compraService;

    public CompraController(CompraService compraService){
        this.compraService = compraService;
    }

    /*##-------------------------------METODOS GET-------------------------------##*/

    @GetMapping
    @ApiResponse(responseCode = "200", description = "Lista de compras")
    public ResponseEntity<List<Compra>> obtenerCompras(){
        return ResponseEntity.ok(compraService.obtenerCompras());
    }

    @GetMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "Compra encontrada")
    @ApiResponse(responseCode = "404", description = "La compra no existe")
    public ResponseEntity<Compra> obtenerCompraById(@PathVariable("id") Long id){
        return ResponseEntity.ok(compraService.obtenerCompraById(id));
    }

    @GetMapping("/usuario/{usuarioId}")
    @ApiResponse(responseCode = "200", description = "Lista de compras del usuario (vacia si no tiene)")
    public ResponseEntity<List<Compra>> obtenerComprasByUsuario(@PathVariable("usuarioId") Long usuarioId){
        return ResponseEntity.ok(compraService.obtenerComprasByUsuario(usuarioId));
    }

    @GetMapping("/mis-compras")
    @ApiResponse(responseCode = "200", description = "Compras del usuario autenticado")
    public ResponseEntity<List<Compra>> misCompras(@AuthenticationPrincipal Jwt jwt) {
        String correo = jwt.getSubject() != null ? jwt.getSubject() : jwt.getClaimAsString("correo");
        return ResponseEntity.ok(compraService.obtenerComprasByCorreo(correo));
    }
}
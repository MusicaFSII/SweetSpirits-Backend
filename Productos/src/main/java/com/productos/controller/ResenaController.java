package com.productos.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.productos.dto.*;
import com.productos.service.ResenaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/productos/{codigo}/resenas")
public class ResenaController {

    private final ResenaService resenaService;

    public ResenaController(ResenaService resenaService) {
        this.resenaService = resenaService;
    }

    @Operation(summary = "Listar opiniones de un producto")
    @ApiResponse(responseCode = "200", description = "Opiniones obtenidas")
    @GetMapping
    public ResponseEntity<List<ResenaDTO>> listar(@PathVariable("codigo") String codigo) {
        return ResponseEntity.ok(resenaService.listar(codigo));
    }

    @Operation(summary = "Agregar opinión", description = "Calificación de 1 a 5 y comentario")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Opinión creada"),
        @ApiResponse(responseCode = "400", description = "Datos inválidos"),
        @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    })
    @PostMapping
    public ResponseEntity<ResenaDTO> crear(@PathVariable("codigo") String codigo,
                                           @Valid @RequestBody ResenaCreateDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resenaService.crear(codigo, dto));
    }
}
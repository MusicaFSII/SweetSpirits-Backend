package com.productos.dto;

import java.time.LocalDateTime;

public record ResenaDTO(Long id, String nombre, int calificacion,
                        String comentario, LocalDateTime fecha) {}
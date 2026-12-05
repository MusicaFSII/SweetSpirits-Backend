package com.productos.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ResenaCreateDTO {
    @NotBlank @Size(max = 60)
    private String nombre;

    @Min(1) @Max(5)
    private int calificacion;

    @NotBlank @Size(max = 1000)
    private String comentario;
}
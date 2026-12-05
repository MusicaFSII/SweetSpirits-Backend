package com.productos.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data 
@NoArgsConstructor 
@AllArgsConstructor 
public class ProductoDTO {
    private String codigo;
    private String nombre;
    private String descripcion;
    private Double precio;
    private Double precioFinal;
    private Double precioIva;
    private Integer stock;
    private String imagenUrl;
    private Boolean enOferta;
    private Integer porcOferta;
    private String codigoCategoria;
    private String nombreCategoria;
    private Double promedioCalificacion;
    private Long totalResenas;
}

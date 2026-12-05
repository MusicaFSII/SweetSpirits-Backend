package com.productos.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.productos.dto.*;
import com.productos.exception.ResourceNotFoundException;
import com.productos.model.Resena;
import com.productos.repository.*;

@Service
public class ResenaService {

    private final ResenaRepository resenaRepo;
    private final ProductoRepository productoRepo;

    public ResenaService(ResenaRepository resenaRepo, ProductoRepository productoRepo) {
        this.resenaRepo = resenaRepo;
        this.productoRepo = productoRepo;
    }

    private void verificarProducto(String codigo) {
        if (!productoRepo.existsByCodigo(codigo)) {
            throw new ResourceNotFoundException("No existe el producto " + codigo);
        }
    }

    private ResenaDTO toDTO(Resena r) {
        return new ResenaDTO(r.getId(), r.getNombre(), r.getCalificacion(),
                             r.getComentario(), r.getFecha());
    }

    @Transactional(readOnly = true)
    public List<ResenaDTO> listar(String codigo) {
        verificarProducto(codigo);
        return resenaRepo.findByProductoCodigoOrderByFechaDesc(codigo)
                         .stream().map(this::toDTO).toList();
    }

    @Transactional
    public ResenaDTO crear(String codigo, ResenaCreateDTO dto) {
        verificarProducto(codigo);
        Resena r = new Resena();
        r.setProductoCodigo(codigo);
        r.setNombre(dto.getNombre().trim());
        r.setCalificacion(dto.getCalificacion());
        r.setComentario(dto.getComentario().trim());
        return toDTO(resenaRepo.save(r));
    }
}
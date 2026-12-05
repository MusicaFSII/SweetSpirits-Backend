package com.example.compras.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.compras.client.UsuarioClient;
import com.example.compras.dto.CompraDTO;
import com.example.compras.exception.CompraNoEncontradaException;
import com.example.compras.mapper.CompraMapper;
import com.example.compras.model.Compra;
import com.example.compras.model.EstadoCompra;
import com.example.compras.repository.CompraRepository;

@Service
public class CompraService {

    private final CompraRepository compraRepo;
    private final CompraMapper compraMapper;
    private final UsuarioClient usuarioClient;

    public CompraService(CompraRepository compraRepo, CompraMapper compraMapper, UsuarioClient usuarioClient){
        this.compraRepo = compraRepo;
        this.compraMapper = compraMapper;
        this.usuarioClient = usuarioClient;
    }

    public List<Compra> obtenerCompras(){
        return compraRepo.findAllByOrderByFechaDesc();
    }

    public Compra obtenerCompraById(Long id){
        return compraRepo.findById(id).orElseThrow(CompraNoEncontradaException::new);
    }

    public List<Compra> obtenerComprasByUsuario(Long usuarioId){
        return compraRepo.findByUsuarioIdOrderByFechaDesc(usuarioId);
    }

    public List<Compra> obtenerComprasByCorreo(String correo){
        Long usuarioId = usuarioClient.obtenerIdPorCorreo(correo);
        return compraRepo.findByUsuarioIdOrderByFechaDesc(usuarioId);
    }

    @Transactional
    public Compra crearPendiente(CompraDTO dto){
        Long usuarioId = usuarioClient.obtenerIdPorCorreo(dto.getCorreo());

        Compra compra = compraMapper.toEntity(dto);
        compra.setUsuarioId(usuarioId);

        double total = compra.getDetalles().stream()
            .mapToDouble(d -> d.getProducto().getPrecio() * d.getCantidad())
            .sum();

        compra.setTotal((double) Math.round(total));
        compra.setFecha(LocalDateTime.now());
        compra.setEstado(EstadoCompra.PENDIENTE);

        return compraRepo.save(compra);
    }

    @Transactional
    public Compra asignarToken(Long compraId, String token){
        Compra compra = obtenerCompraById(compraId);
        compra.setTokenWebpay(token);
        return compraRepo.save(compra);
    }

    public Compra obtenerPorToken(String token){
        return compraRepo.findByTokenWebpay(token).orElseThrow(CompraNoEncontradaException::new);
    }

    @Transactional
    public Compra cambiarEstado(Long compraId, EstadoCompra estado){
        Compra compra = obtenerCompraById(compraId);
        compra.setEstado(estado);
        return compraRepo.save(compra);
    }
}
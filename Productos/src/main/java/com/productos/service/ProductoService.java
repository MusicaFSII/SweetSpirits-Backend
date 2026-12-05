package com.productos.service;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.productos.dto.ItemStockDTO;
import com.productos.dto.ProdAgregarDTO;
import com.productos.dto.ProductoCreateDTO;
import com.productos.dto.ProductoDTO;
import com.productos.dto.ProductoUpdateDTO;
import com.productos.dto.ResumenResena;
import com.productos.exception.ResourceNotFoundException;
import com.productos.exception.StockInsuficienteException;
import com.productos.mapper.ProductoMapper;
import com.productos.model.Producto;
import com.productos.repository.ProductoRepository;
import com.productos.repository.ResenaRepository;

@Service 
public class ProductoService {

    @Autowired 
    private ProductoRepository productoRepo;

    @Autowired 
    private ProductoMapper productoMapper;

    @Autowired
    private FileStorageService storage;

    @Autowired
    private ResenaRepository resenaRepo;

    public ProductoService(ProductoRepository productoRepo,
                           ProductoMapper productoMapper,
                           FileStorageService storage) {
        this.productoRepo = productoRepo;
        this.productoMapper = productoMapper;
        this.storage = storage;
    }

    /*##-------------------------------AUXILIARES PARA CALIFICACIONES-------------------------------##*/

    /*Redondea a 1 decimal (3.666 -> 3.7) */
    private double redondear(Double v) {
        return v == null ? 0.0 : Math.round(v * 10.0) / 10.0;
    }

    /*Resumen de todos los productos en una sola consulta (código -> promedio y total) */
    private Map<String, ResumenResena> resumenes() {
        return resenaRepo.resumenPorProducto().stream()
            .collect(Collectors.toMap(ResumenResena::getProductoCodigo, r -> r));
    }

    /*Convierte usando el resumen ya cargado (para listas) */
    private ProductoDTO aDTO(Producto p, Map<String, ResumenResena> resumenes) {
        ResumenResena r = resumenes.get(p.getCodigo());
        return r == null
            ? productoMapper.toDTO(p)
            : productoMapper.toDTO(p, redondear(r.getPromedio()), r.getTotal());
    }

    /*Convierte consultando el resumen de un solo producto */
    private ProductoDTO aDTO(Producto p) {
        ResumenResena r = resenaRepo.resumenDeProducto(p.getCodigo());
        return r == null || r.getTotal() == null || r.getTotal() == 0
            ? productoMapper.toDTO(p)
            : productoMapper.toDTO(p, redondear(r.getPromedio()), r.getTotal());
    }

    /*##-------------------------------METODOS PARA OBTENER PRODUCTOS (GET)-------------------------------##*/

    /*------------Método para obtener todos los productos------------*/
    @Transactional(readOnly = true)
    public List<ProductoDTO> obtenerProductos(){
        Map<String, ResumenResena> res = resumenes();
        return productoRepo.findAll().stream().map(p -> aDTO(p, res)).toList();
    }

    /*------------Método para obtener productos por el código------------*/
    @Transactional(readOnly = true)
    public ProductoDTO obtenerProductosByCodigo(String codigo){
        Producto producto = productoRepo.findByCodigo(codigo);
        if (producto == null) {
            throw new ResourceNotFoundException("No existe el producto " + codigo);
        }
        return aDTO(producto);
    }

    /*------------Método para obtener productos por id de categoría------------*/
    public List<Producto> obtenerProductosByCodigoCategoria(String codigoCategoria){
        return productoRepo.findByCodigoCategoria(codigoCategoria);
    }

    /*------------Método para obtener productos que tiene ofertas activas------------*/
    @Transactional(readOnly = true)
    public List<ProductoDTO> obtenerProductosOfertas(){
        Map<String, ResumenResena> res = resumenes();
        return productoRepo.findProductosOfertas().stream().map(p -> aDTO(p, res)).toList();
    }


    /*##-------------------------------METODOS PARA AGREGAR PRODUCTOS (POST)-------------------------------*/

    /*------------Método para agregar nuevos productos------------*/
    @Transactional
    public ProductoDTO registrarProducto(ProductoCreateDTO dto) throws IOException {
        Producto producto = productoMapper.toEntity(dto);
        producto.setImagenProducto(storage.guardar(dto.getImagen()));
        producto = productoRepo.save(producto);
        producto.setCodigo("PR-" + producto.getIdProducto());
        return productoMapper.toDTO(producto);
    }

    /*------------Método para agregar productos a compras-----------*/
    public List<ProdAgregarDTO> obtenerPorCodigos(List<String> codigos) {
        List<Producto> prods = productoRepo.findByCodigoIn(codigos);
        return prods.stream()
                .map(p -> new ProdAgregarDTO(
                    p.getCodigo(),
                    p.getNombre(),
                    p.isEnOferta() 
                    ? p.getPrecio() * (1 - p.getPorcOferta() / 100.0) : p.getPrecio()
                ))
                .collect(Collectors.toList());
    }

    /*##-------------------------------METODOS PARA ACTUALIZAR PRODUCTOS (PUT)-------------------------------##*/

    /*------------Método para actualizar productos------------*/
    @Transactional
    public ProductoDTO actualizarProducto(String codigo, ProductoUpdateDTO dto) throws IOException {
        Producto existing = productoRepo.findByCodigo(codigo);
        if (existing == null) {
            throw new ResourceNotFoundException("No existe el producto " + codigo);
        }

        productoMapper.actualizarEntity(existing, dto);

        if (dto.getImagen() != null && !dto.getImagen().isEmpty()) {
            String anterior = existing.getImagenProducto();
            existing.setImagenProducto(storage.guardar(dto.getImagen()));
            storage.eliminar(anterior);
        }

        return aDTO(productoRepo.save(existing));
    }

    /*------------Método para descontar stock al comprar------------*/
    @Transactional
    public void descontarStock(List<ItemStockDTO> items) {
        for (ItemStockDTO item : items) {
            int filas = productoRepo.descontarStock(item.getCodigo(), item.getCantidad());
            if (filas == 0) {
                if (productoRepo.findByCodigo(item.getCodigo()) == null) {
                    throw new ResourceNotFoundException("No existe el producto " + item.getCodigo());
                }
                throw new StockInsuficienteException(
                    "Stock insuficiente para " + item.getCodigo());
            }
        }
    }

    /*------------Método para reponer stock (compra fallida / anulada)------------*/
    @Transactional
    public void reponerStock(List<ItemStockDTO> items) {
        for (ItemStockDTO item : items) {
            productoRepo.reponerStock(item.getCodigo(), item.getCantidad());
        }
    }

    /*##-------------------------------METODOS PARA ELIMINAR PRODUCTOS (DELETE)-------------------------------##*/

    /*------------Método para eliminar productos------------*/
    @Transactional
    public void eliminarProducto(String codigo) {
        Producto existing = productoRepo.findByCodigo(codigo);
        if (existing == null) {
            throw new ResourceNotFoundException("No existe el producto " + codigo);
        }
        resenaRepo.deleteByProductoCodigo(codigo);
        productoRepo.delete(existing);
    }
}
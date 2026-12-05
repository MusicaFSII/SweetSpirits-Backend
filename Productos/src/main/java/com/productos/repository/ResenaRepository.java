package com.productos.repository;

import java.util.List;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.productos.model.Resena;
import com.productos.dto.ResumenResena;

@Repository
public interface ResenaRepository extends JpaRepository<Resena, Long> {

    List<Resena> findByProductoCodigoOrderByFechaDesc(String productoCodigo);

    @Modifying
    @Query("DELETE FROM Resena r WHERE r.productoCodigo = :codigo")
    void deleteByProductoCodigo(@Param("codigo") String codigo);
    
    @Query("SELECT r.productoCodigo AS productoCodigo, AVG(r.calificacion) AS promedio, COUNT(r) AS total " +
       "FROM Resena r GROUP BY r.productoCodigo")
    List<ResumenResena> resumenPorProducto();

    @Query("SELECT AVG(r.calificacion) AS promedio, COUNT(r) AS total " +
       "FROM Resena r WHERE r.productoCodigo = :codigo")
    ResumenResena resumenDeProducto(@Param("codigo") String codigo);
}
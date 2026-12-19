package com.artsistintown.demo.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.artsistintown.demo.model.AccionAdmin;
import com.artsistintown.demo.model.LogAdmin;

public interface LogAdminRepository extends JpaRepository<LogAdmin, Long> {

    // filtros del panel; cada uno se ignora si llega a null
    @Query("""
            select l from LogAdmin l
            where (:accion is null or l.accion = :accion)
              and (:texto is null
                   or lower(l.nombreAdmin) like lower(concat('%', :texto, '%'))
                   or lower(l.detalle) like lower(concat('%', :texto, '%')))
            """)
    Page<LogAdmin> filtrar(AccionAdmin accion, String texto, Pageable pageable);
}

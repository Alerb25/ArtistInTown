package com.artsistintown.demo.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.artsistintown.demo.model.Entrada;

public interface EntradaRepository extends JpaRepository<Entrada, Long> {
    boolean existsByCodigoEntrada(String codigo);
    boolean existsByUsuarioUsuarioIdAndConciertoConciertoId(Long usuarioId, Long conciertoId);
    Page<Entrada> findByUsuarioUsuarioId(Long usuarioId, Pageable pageable);
}
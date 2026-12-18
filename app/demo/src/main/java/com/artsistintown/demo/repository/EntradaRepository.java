package com.artsistintown.demo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.artsistintown.demo.model.Entrada;

public interface EntradaRepository extends JpaRepository<Entrada, Long> {
    boolean existsByCodigoEntrada(String codigo);

    boolean existsByUsuarioUsuarioIdAndConciertoConciertoId(Long usuarioId, Long conciertoId);

    boolean existsByUsuarioUsuarioId(Long usuarioId);

    boolean existsByConciertoConciertoId(Long conciertoId);

    long countByConciertoConciertoId(Long conciertoId);

    Optional<Entrada> findByUsuarioUsuarioIdAndConciertoConciertoId(Long usuarioId, Long conciertoId);

    Page<Entrada> findByUsuarioUsuarioId(Long usuarioId, Pageable pageable);

    List<Entrada> findTop5ByOrderByEntradaIdDesc();
}

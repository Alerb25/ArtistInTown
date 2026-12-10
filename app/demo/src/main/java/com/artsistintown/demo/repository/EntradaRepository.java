package com.artsistintown.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.artsistintown.demo.model.Entrada;

public interface EntradaRepository extends JpaRepository<Entrada, Integer> {
    boolean existsByCodigoEntrada(String codigo);
    List<Entrada> findByUsuarioUsuarioId(Integer usuarioId);
}

package com.artsistintown.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.artsistintown.demo.model.Concierto;

public interface ConciertoRepository extends JpaRepository<Concierto, Integer> {
    List<Concierto> findByCiudadIgnoreCase(String ciudad);
    List<Concierto> findByArtistaArtistaId(Integer artistaId);
}
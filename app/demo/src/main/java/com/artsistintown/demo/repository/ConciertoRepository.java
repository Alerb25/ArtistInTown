package com.artsistintown.demo.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.artsistintown.demo.model.Concierto;

public interface ConciertoRepository extends JpaRepository<Concierto, Long> {
    Page<Concierto> findByCiudadIgnoreCase(String ciudad, Pageable pageable);
    Page<Concierto> findByArtistaArtistaId(Long artistaId, Pageable pageable);
}
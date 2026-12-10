package com.artsistintown.demo.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.artsistintown.demo.model.Artista;

public interface ArtistaRepository extends JpaRepository<Artista, Long> {
    Page<Artista> findByGeneroMusicaIgnoreCase(String genero, Pageable pageable);
    List<Artista> findTop10ByOrderByOyentesMensualesDesc();
}
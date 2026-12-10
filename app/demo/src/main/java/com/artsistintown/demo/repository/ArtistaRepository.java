package com.artsistintown.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.artsistintown.demo.model.Artista;

public interface ArtistaRepository extends JpaRepository<Artista, Integer> {
    List<Artista> findByGeneroMusicaIgnoreCase(String genero);
    List<Artista> findTop10ByOrderByOyentesMensualesDesc();
}
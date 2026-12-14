package com.artsistintown.demo.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.service.ArtistaService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/artistas")
@RequiredArgsConstructor
public class ArtistaController {

    private final ArtistaService artistaService;

    @GetMapping
    public List<ArtistaResponse> buscar(@RequestParam String nombre) {
        return artistaService.buscarPorNombre(nombre);
    }

    @GetMapping("/{id}")
    public ArtistaResponse obtener(@PathVariable String id) {
        return artistaService.buscarPorId(id);
    }
}

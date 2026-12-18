package com.artsistintown.demo.web;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import lombok.extern.slf4j.Slf4j;

/**
 * Errores de la API que no son culpa del servidor. Los servicios ya comprueban los casos
 * habituales (email repetido, entrada duplicada...), pero dos peticiones simultaneas pueden
 * saltarse esas comprobaciones y chocar con una restriccion de la BD: eso es un 409, no un 500.
 */
@RestControllerAdvice(annotations = RestController.class)
@Slf4j
public class ApiErrores {

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail conflicto(DataIntegrityViolationException e) {
        log.warn("Violacion de integridad: {}", e.getMostSpecificCause().getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "La operación choca con datos existentes");
    }
}

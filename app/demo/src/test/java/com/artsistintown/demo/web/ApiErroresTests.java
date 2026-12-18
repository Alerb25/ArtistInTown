package com.artsistintown.demo.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class ApiErroresTests {

    @Test
    void unaViolacionDeIntegridadEsUn409() {
        var problema = new ApiErrores().conflicto(new DataIntegrityViolationException("duplicado"));
        assertThat(problema.getStatus()).isEqualTo(409);
    }
}

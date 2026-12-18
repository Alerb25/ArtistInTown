package com.artsistintown.demo.web;

import java.util.Locale;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.FixedLocaleResolver;

@Configuration
public class WebConfig {

    // la web esta en espanyol: fechas y numeros de las plantillas en espanyol
    // aunque el navegador pida otro idioma
    @Bean
    LocaleResolver localeResolver() {
        return new FixedLocaleResolver(Locale.of("es", "ES"));
    }
}

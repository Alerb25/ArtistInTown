package com.artsistintown.demo.email;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

import io.mailtrap.client.MailtrapClient;
import io.mailtrap.config.MailtrapConfig;
import io.mailtrap.factory.MailtrapClientFactory;
import io.mailtrap.model.request.emails.Address;
import io.mailtrap.model.request.emails.MailtrapMail;
import lombok.extern.slf4j.Slf4j;

/**
 * Envia emails transaccionales con Mailtrap.
 * Si no hay token configurado no envia nada: asi la app y los tests arrancan sin credenciales.
 */
@Service
@Slf4j
public class EmailService {

    private final MailtrapClient client;
    private final Address remitente;

    public EmailService(@Value("${mailtrap.token:}") String token,
            @Value("${mailtrap.from-email}") String fromEmail,
            @Value("${mailtrap.from-name}") String fromName) {
        this.remitente = new Address(fromEmail, fromName);
        if (token == null || token.isBlank()) {
            log.warn("MAILTRAP_API_TOKEN no configurado: no se enviaran emails");
            this.client = null;
        } else {
            this.client = MailtrapClientFactory.createMailtrapClient(
                    new MailtrapConfig.Builder().token(token).build());
        }
    }

    // solo tras el commit (si la entrada no se guarda no hay email) y en otro hilo
    // para no retrasar la respuesta HTTP
    @Async
    @TransactionalEventListener
    public void entradaCreada(EntradaCreadaEvent e) {
        String texto = """
                Hola %s,

                Tu entrada para %s esta confirmada.

                Fecha: %s
                Lugar: %s, %s
                Codigo de entrada: %s

                Nos vemos alli.
                Artist In Town
                """.formatted(e.nombreUsuario(), e.nombreArtista(), e.fecha(),
                e.recinto(), e.ciudad(), e.codigoEntrada());

        enviar(e.email(), "Entrada confirmada: " + e.nombreArtista(), texto, "Entrada confirmada");
    }

    void enviar(String para, String asunto, String texto, String categoria) {
        if (client == null) {
            return;
        }
        MailtrapMail mail = MailtrapMail.builder()
                .from(remitente)
                .to(List.of(new Address(para)))
                .subject(asunto)
                .text(texto)
                .category(categoria)
                .build();
        try {
            client.send(mail);
        } catch (Exception ex) {
            // un fallo del email no debe deshacer la entrada ya creada
            log.error("No se pudo enviar el email '{}' a {}", asunto, para, ex);
        }
    }
}

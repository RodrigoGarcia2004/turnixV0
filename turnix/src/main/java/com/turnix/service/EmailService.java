package com.turnix.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Servicio de envío de emails vía Resend (https://resend.com).
 * Usa el HttpClient nativo de Java 11+. No requiere SDK adicional.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String RESEND_URL = "https://api.resend.com/emails";

    private final String apiKey;
    private final String from;
    private final HttpClient http;
    private final ObjectMapper mapper = new ObjectMapper();

    public EmailService(
            @Value("${turnix.resend.api-key:}") String apiKey,
            @Value("${turnix.resend.from:onboarding@resend.dev}") String from
    ) {
        this.apiKey = apiKey;
        this.from = from;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    /**
     * Envía el código de verificación al email del paciente.
     * Lanza RuntimeException si Resend responde con error.
     */
    public void enviarCodigoVerificacion(String emailDestino, String nombre, String codigo) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new RuntimeException("Servicio de email no configurado (RESEND_API_KEY vacío)");
        }

        String nombreSeguro = (nombre == null || nombre.isBlank()) ? "paciente" : nombre;
        String html = """
                <!DOCTYPE html>
                <html><body style="font-family: Arial, sans-serif; background:#F4F7FA; padding:30px;">
                  <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="max-width:560px; margin:auto; background:white; border-radius:14px; overflow:hidden; box-shadow:0 4px 14px rgba(0,0,0,.08);">
                    <tr><td style="background:#009688; padding:22px; text-align:center; color:white;">
                      <div style="font-size:26px; font-weight:800;">🏥 Turnix</div>
                      <div style="font-size:13px; opacity:.9;">Sistema integrado de salud</div>
                    </td></tr>
                    <tr><td style="padding:30px;">
                      <h2 style="color:#0E2438; margin:0 0 12px;">Hola, %s 👋</h2>
                      <p style="color:#334155; line-height:1.6;">Gracias por registrarte en <b>Turnix</b>. Para activar tu cuenta de paciente, introduce este código en la aplicación:</p>
                      <div style="margin:28px 0; text-align:center;">
                        <div style="display:inline-block; background:#E6F7F5; color:#00897B; font-size:34px; font-weight:800; letter-spacing:10px; padding:18px 28px; border-radius:12px; border:2px dashed #00897B;">%s</div>
                      </div>
                      <p style="color:#64748B; font-size:13px; line-height:1.5;">Este código caduca en <b>10 minutos</b>. Si no has solicitado esta verificación, puedes ignorar este correo.</p>
                    </td></tr>
                    <tr><td style="background:#F8FAFC; padding:16px; text-align:center; font-size:12px; color:#94A3B8;">
                      © Turnix · Este mensaje se envió automáticamente, no respondas a él.
                    </td></tr>
                  </table>
                </body></html>
                """.formatted(escape(nombreSeguro), codigo);

        Map<String, Object> body = Map.of(
                "from", from,
                "to", List.of(emailDestino),
                "subject", "Turnix · Código de verificación " + codigo,
                "html", html
        );

        try {
            String json = mapper.writeValueAsString(body);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(RESEND_URL))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(15))
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 200 && res.statusCode() < 300) {
                log.info("Email de verificación enviado a {}", emailDestino);
            } else {
                log.error("Error Resend ({}): {}", res.statusCode(), res.body());
                throw new RuntimeException("No se pudo enviar el correo de verificación (" + res.statusCode() + ")");
            }
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.error("Fallo enviando email a {}", emailDestino, e);
            throw new RuntimeException("Fallo al enviar el correo de verificación: " + e.getMessage(), e);
        }
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}

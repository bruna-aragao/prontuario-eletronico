package com.health.prontuario.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Serviço JWT HS256 leve usando apenas Java padrão e Jackson (sem dependências extras). */
@Service
public class JwtService {

    private static final long EXPIRACAO_SEG = 8 * 3600L;
    private static final String HEADER_B64 = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final byte[] segredo;
    private final ObjectMapper mapper;

    public JwtService(@Value("${app.jwt.secret:}") String segredoConfigurado, ObjectMapper mapper) {
        this.mapper = mapper;
        if (segredoConfigurado != null && !segredoConfigurado.isBlank()) {
            this.segredo = segredoConfigurado.getBytes(StandardCharsets.UTF_8);
        } else {
            byte[] aleatorio = new byte[32];
            new SecureRandom().nextBytes(aleatorio);
            this.segredo = aleatorio;
        }
    }

    public String gerarToken(String login, String perfil) {
        try {
            long agora = Instant.now().getEpochSecond();
            ObjectNode payload = mapper.createObjectNode();
            payload.put("sub", login);
            payload.put("role", perfil);
            payload.put("iat", agora);
            payload.put("exp", agora + EXPIRACAO_SEG);
            String payloadB64 = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mapper.writeValueAsBytes(payload));
            String assinatura = assinar(HEADER_B64 + "." + payloadB64);
            return HEADER_B64 + "." + payloadB64 + "." + assinatura;
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao gerar token JWT", e);
        }
    }

    /** Valida assinatura e expiração; devolve o login (sub) ou null se inválido. */
    public String validarEExtrairLogin(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String[] partes = token.split("\\.");
        if (partes.length != 3) {
            return null;
        }
        try {
            String esperado = assinar(partes[0] + "." + partes[1]);
            if (!MessageDigest.isEqual(
                    esperado.getBytes(StandardCharsets.US_ASCII),
                    partes[2].getBytes(StandardCharsets.US_ASCII))) {
                return null;
            }
            byte[] json = Base64.getUrlDecoder().decode(partes[1]);
            JsonNode node = mapper.readTree(json);
            long exp = node.path("exp").asLong(0);
            if (exp < Instant.now().getEpochSecond()) {
                return null;
            }
            String sub = node.path("sub").asText("");
            return sub.isBlank() ? null : sub;
        } catch (Exception e) {
            return null;
        }
    }

    private String assinar(String dados) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(segredo, "HmacSHA256"));
        byte[] sig = mac.doFinal(dados.getBytes(StandardCharsets.UTF_8));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(sig);
    }
}

package df.digitalfix_ms_workorders.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Genera y valida tokens únicos de seguimiento por Orden de Trabajo (HMAC-SHA256)
 * para construir URLs públicas sin exponer IDs secuenciales sin firma.
 */
@Service
public class TrackingTokenService {

    private final byte[] secretBytes;

    public TrackingTokenService(
            @Value("${LOCAL_JWT_SECRET:DigitalFixLocalSecretKey2026ParaTecnicosYClientesMin32Chars!}") String secret
    ) {
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String generarToken(Long idOrdenTrabajo) {
        String firma = firmar(String.valueOf(idOrdenTrabajo));
        return idOrdenTrabajo + "-" + firma;
    }

    public String construirUrlSeguimiento(Long idOrdenTrabajo, String frontendPublicUrl) {
        String raw = frontendPublicUrl != null ? frontendPublicUrl.split(",")[0].trim() : "http://localhost:4200";
        String base = raw.isEmpty() ? "http://localhost:4200" : raw.replaceAll("/+$", "");
        return base + "/seguimiento/" + generarToken(idOrdenTrabajo);
    }

    public Long validarYExtraerId(String token) {
        if (token == null || !token.contains("-")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Link de seguimiento inválido");
        }
        int sep = token.indexOf('-');
        String idPart = token.substring(0, sep);
        String sigPart = token.substring(sep + 1);
        try {
            Long id = Long.parseLong(idPart);
            String esperada = firmar(idPart);
            if (!MessageDigest.isEqual(esperada.getBytes(StandardCharsets.UTF_8), sigPart.getBytes(StandardCharsets.UTF_8))) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Link de seguimiento inválido");
            }
            return id;
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Link de seguimiento inválido");
        }
    }

    private String firmar(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
            byte[] raw = mac.doFinal(("ot-track:" + payload).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(raw).substring(0, 16);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo firmar el token de seguimiento", e);
        }
    }
}


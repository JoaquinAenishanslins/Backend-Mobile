package cl.duoc.corpaliv.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.server.mvc.filter.HttpHeadersFilter;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.function.ServerRequest;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * Inyecta la identidad del usuario en los headers que el gateway reenvía a los
 * microservicios internos. Se usa el punto de extensión oficial del Gateway MVC
 * ({@link HttpHeadersFilter.RequestHttpHeadersFilter}), que recibe la petición
 * saliente ya construida.
 *
 * <p>Los headers del cliente se sobrescriben siempre con los datos del JWT
 * validado; si no hay token válido, se eliminan para evitar suplantación.</p>
 */
@Component
public class IdentityHeadersFilter implements HttpHeadersFilter.RequestHttpHeadersFilter {

    public static final String EMAIL_HEADER = "X-User-Email";
    public static final String ROLE_HEADER = "X-User-Role";

    private final SecretKey key;

    public IdentityHeadersFilter(
            @Value("${jwt.secret:esta_es_mi_compleja_clave_secreta}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public HttpHeaders apply(HttpHeaders headers, ServerRequest request) {
        String authorization = request.headers().firstHeader("Authorization");

        if (authorization == null || !authorization.startsWith("Bearer ")) {
            headers.remove(EMAIL_HEADER);
            headers.remove(ROLE_HEADER);
            return headers;
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(authorization.substring(7))
                    .getPayload();

            headers.set(EMAIL_HEADER, claims.getSubject());
            headers.set(ROLE_HEADER, claims.get("role", String.class));
        } catch (Exception e) {
            headers.remove(EMAIL_HEADER);
            headers.remove(ROLE_HEADER);
        }
        return headers;
    }
}

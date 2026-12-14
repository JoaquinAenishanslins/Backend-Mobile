package cl.duoc.corpaliv.gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtAuthFilterTest {

    private static final String SECRET = "esta_es_mi_compleja_clave_secreta";
    private JwtAuthFilter filter;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthFilter(SECRET);
    }

    private String token(String email, String role) {
        Date now = new Date();
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    private MockHttpServletResponse ejecutar(String method, String path, String authorization) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setRequestURI(path);
        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }

    private void allowing(String method, String path, String role) throws Exception {
        MockHttpServletResponse response = ejecutar(method, path, "Bearer " + token("u@x.cl", role));
        assertEquals(200, response.getStatus(), "Debería permitir " + method + " " + path + " para " + role);
    }

    private void denying(String method, String path, String role, int esperado) throws Exception {
        MockHttpServletResponse response = ejecutar(method, path, "Bearer " + token("u@x.cl", role));
        assertEquals(esperado, response.getStatus(), "Debería denegar " + method + " " + path + " para " + role);
    }

    @Test
    void voluntario_puede_enviar_postulacion() throws Exception {
        allowing("POST", "/api/postulaciones", "VOLUNTARIO");
    }

    @Test
    void donante_puede_listar_postulaciones() throws Exception {
        allowing("GET", "/api/postulaciones", "DONANTE");
    }

    @Test
    void admin_puede_listar_postulaciones() throws Exception {
        allowing("GET", "/api/postulaciones", "ADMIN");
    }

    @Test
    void empresa_no_puede_usar_postulaciones() throws Exception {
        denying("POST", "/api/postulaciones", "EMPRESA", 403);
    }

    @Test
    void voluntario_sigue_sin_poder_usar_solicitudes() throws Exception {
        denying("POST", "/api/solicitudes", "VOLUNTARIO", 403);
    }

    @Test
    void empresa_puede_enviar_solicitud_de_alianza() throws Exception {
        allowing("POST", "/api/solicitudes", "EMPRESA");
    }

    @Test
    void admin_puede_cambiar_estado_de_solicitud() throws Exception {
        allowing("PUT", "/api/solicitudes/1", "ADMIN");
    }

    @Test
    void sin_token_es_401() throws Exception {
        MockHttpServletResponse response = ejecutar("POST", "/api/postulaciones", null);
        assertEquals(401, response.getStatus());
    }

    @Test
    void token_invalido_es_401() throws Exception {
        MockHttpServletResponse response = ejecutar("POST", "/api/postulaciones", "Bearer no.es.un.jwt");
        assertEquals(401, response.getStatus());
    }

    @Test
    void admin_puede_cambiar_estado_de_postulacion() throws Exception {
        allowing("PUT", "/api/postulaciones/1", "ADMIN");
    }

    @Test
    void voluntario_no_puede_cambiar_estado_de_postulacion() throws Exception {
        denying("PUT", "/api/postulaciones/1", "VOLUNTARIO", 403);
    }
}

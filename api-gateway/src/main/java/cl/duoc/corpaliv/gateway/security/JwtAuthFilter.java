package cl.duoc.corpaliv.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final SecretKey key;

    public JwtAuthFilter(@Value("${jwt.secret:esta_es_mi_compleja_clave_secreta}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();

        if ("OPTIONS".equalsIgnoreCase(method)) return true;
        if (path.equals("/auth/login") || path.equals("/auth/register") || path.equals("/auth/forgot-password") || path.equals("/auth/reset-password")) return true;
        if (path.startsWith("/api/productos") && "GET".equalsIgnoreCase(method)) return true;

        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            deny(response, 401, "Token ausente o inválido");
            return;
        }

        String role;
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(header.substring(7))
                    .getPayload();
            role = claims.get("role", String.class);
        } catch (Exception e) {
            deny(response, 401, "Token inválido o vencido");
            return;
        }
        
        if (!isAllowed(request.getRequestURI(), request.getMethod(), role)) {
            deny(response, 403, "Acceso denegado para el rol: " + role);
            return;
        }

        filterChain.doFilter(request, response);

    }

    private boolean isAllowed(String path, String method, String role) {
        if (role == null) return false; 
        if (path.startsWith("/api/productos")) {
            return "ADMIN".equals(role);
        }

        if (path.startsWith("/api/solicitudes")) {
            if ("PUT".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method)) {
                return "ADMIN".equals(role);
            }
            return "ADMIN".equals(role) || "EMPRESA".equals(role);
            
        }

        // Postulaciones de comunidad: VOLUNTARIO y DONANTE pueden enviar y ver
        // solo las suyas; ADMIN puede ver todas y cambiar el estado.
        // EMPRESA usa /api/solicitudes.
        if (path.startsWith("/api/postulaciones")) {
            if ("PUT".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method)) {
                return "ADMIN".equals(role);
            }
            return "ADMIN".equals(role)
                    || "VOLUNTARIO".equals(role)
                    || "DONANTE".equals(role);
        }

        return true;
    }

    private void deny(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\": \"" + message + "\"}");
    }

}

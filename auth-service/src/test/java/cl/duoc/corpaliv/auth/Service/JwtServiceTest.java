package cl.duoc.corpaliv.auth.Service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "esta_es_mi_compleja_clave_secreta";
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET);
    }

    @Test
    void generateToken_guarda_email_y_rol() {
        String token = jwtService.generateToken("empresa@x.cl", "EMPRESA");

        assertNotNull(token);
        assertEquals("empresa@x.cl", jwtService.getEmailFromToken(token));
        assertEquals("EMPRESA", jwtService.getRoleFromToken(token));
        assertTrue(jwtService.isValid(token));
    }

    @Test
    void getEmailFromToken_acepta_prefijo_Bearer() {
        String token = jwtService.generateToken("donante@x.cl", "DONANTE");

        assertEquals("donante@x.cl", jwtService.getEmailFromToken("Bearer " + token));
    }

    @Test
    void token_nulo_o_vacio_es_invalido() {
        assertNull(jwtService.getEmailFromToken(null));
        assertNull(jwtService.getEmailFromToken(""));
        assertNull(jwtService.getEmailFromToken("   "));
        assertFalse(jwtService.isValid(null));
        assertFalse(jwtService.isValid(""));
    }

    @Test
    void token_basura_es_invalido() {
        assertNull(jwtService.getEmailFromToken("esto.no.es.un.jwt"));
        assertFalse(jwtService.isValid("esto.no.es.un.jwt"));
    }

    @Test
    void token_firmado_con_otro_secreto_es_invalido() {
        JwtService otro = new JwtService("otra_clave_secreta_completamente_distinta_123");
        String tokenAjeno = otro.generateToken("intruso@x.cl", "ADMIN");

        assertFalse(jwtService.isValid(tokenAjeno));
        assertNull(jwtService.getEmailFromToken(tokenAjeno));
    }
}

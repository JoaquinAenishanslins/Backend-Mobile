package cl.duoc.corpaliv.auth.Service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HashServiceTest {

    private final HashService hashService = new HashService();

    @Test
    void sha1_de_123456_coincide_con_valor_conocido() {
        assertEquals("7c4a8d09ca3762af61e59520943dc26494f8941b", hashService.sha1("123456"));
    }

    @Test
    void sha1_es_determinista() {
        assertEquals(hashService.sha1("corpaliv"), hashService.sha1("corpaliv"));
    }

    @Test
    void sha1_de_inputs_distintos_es_distinto() {
        assertNotEquals(hashService.sha1("123456"), hashService.sha1("123457"));
    }

    @Test
    void sha1_siempre_mide_40_caracteres_hex() {
        String hash = hashService.sha1("lo que sea");
        assertEquals(40, hash.length());
        assertTrue(hash.matches("[0-9a-f]{40}"));
    }

    @Test
    void sha1_de_texto_vacio() {
        assertEquals("da39a3ee5e6b4b0d3255bfef95601890afd80709", hashService.sha1(""));
    }
}

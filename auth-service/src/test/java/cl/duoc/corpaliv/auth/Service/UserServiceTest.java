package cl.duoc.corpaliv.auth.Service;

import cl.duoc.corpaliv.auth.Model.Role;
import cl.duoc.corpaliv.auth.Model.UserModel;
import cl.duoc.corpaliv.auth.Repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private JwtService jwtService;
    @Mock private HashService hashService;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, jwtService, hashService);
    }

    private UserModel usuario(String email, String passwordHasheada, Role role) {
        UserModel u = new UserModel();
        u.setEmail(email);
        u.setPassword(passwordHasheada);
        u.setRole(role);
        return u;
    }

    // ---------- login ----------

    @Test
    void login_credenciales_correctas_devuelve_token() {
        UserModel user = usuario("empresa@x.cl", "hash123", Role.EMPRESA);
        when(userRepository.findByEmail("empresa@x.cl")).thenReturn(user);
        when(hashService.sha1("123456")).thenReturn("hash123");
        when(jwtService.generateToken("empresa@x.cl", "EMPRESA")).thenReturn("token-jwt");

        String token = userService.login("empresa@x.cl", "123456");

        assertEquals("token-jwt", token);
        verify(jwtService).generateToken("empresa@x.cl", "EMPRESA");
    }

    @Test
    void login_clave_incorrecta_devuelve_null() {
        UserModel user = usuario("empresa@x.cl", "hash123", Role.EMPRESA);
        when(userRepository.findByEmail("empresa@x.cl")).thenReturn(user);
        when(hashService.sha1("mala")).thenReturn("otro-hash");

        assertNull(userService.login("empresa@x.cl", "mala"));
        verifyNoInteractions(jwtService);
    }

    @Test
    void login_usuario_inexistente_devuelve_null() {
        when(userRepository.findByEmail("nadie@x.cl")).thenReturn(null);

        assertNull(userService.login("nadie@x.cl", "123456"));
        verifyNoInteractions(hashService, jwtService);
    }

    // ---------- register ----------

    @Test
    void register_usuario_nuevo_guarda_con_hash_y_rol() {
        when(userRepository.findByEmail("nuevo@x.cl")).thenReturn(null);
        when(hashService.sha1("123456")).thenReturn("hash123");

        String mensaje = userService.register("nuevo@x.cl", "123456", "empresa");

        assertEquals("Usuario registrado exitosamente!", mensaje);

        ArgumentCaptor<UserModel> captor = ArgumentCaptor.forClass(UserModel.class);
        verify(userRepository).save(captor.capture());
        UserModel guardado = captor.getValue();
        assertEquals("nuevo@x.cl", guardado.getEmail());
        assertEquals("hash123", guardado.getPassword());
        assertEquals(Role.EMPRESA, guardado.getRole());
    }

    @Test
    void register_usuario_existente_no_guarda() {
        when(userRepository.findByEmail("empresa@x.cl"))
                .thenReturn(usuario("empresa@x.cl", "hash", Role.EMPRESA));

        assertEquals("Usuario ya existe!", userService.register("empresa@x.cl", "123456", "EMPRESA"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_rol_invalido_no_guarda() {
        when(userRepository.findByEmail("nuevo@x.cl")).thenReturn(null);

        assertEquals("Rol inválido!, Usar EMPRESA, DONANTE O VOLUNTARIO",
                userService.register("nuevo@x.cl", "123456", "JEFE"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_rol_admin_es_rechazado() {
        when(userRepository.findByEmail("jefe@x.cl")).thenReturn(null);

        assertEquals("No se puede registrar un usuario con rol ADMIN!",
                userService.register("jefe@x.cl", "123456", "ADMIN"));
        verify(userRepository, never()).save(any());
    }

    // ---------- getUser ----------

    @Test
    void getUser_con_token_valido_devuelve_email_y_rol() {
        when(jwtService.getEmailFromToken("Bearer token")).thenReturn("empresa@x.cl");
        when(userRepository.findByEmail("empresa@x.cl"))
                .thenReturn(usuario("empresa@x.cl", "hash", Role.EMPRESA));

        Map<String, String> perfil = userService.getUser("Bearer token");

        assertNotNull(perfil);
        assertEquals("empresa@x.cl", perfil.get("email"));
        assertEquals("EMPRESA", perfil.get("role"));
    }

    @Test
    void getUser_con_token_invalido_devuelve_null() {
        when(jwtService.getEmailFromToken("malo")).thenReturn(null);

        assertNull(userService.getUser("malo"));
        verifyNoInteractions(userRepository);
    }

    // ---------- generateResetCode ----------

    @Test
    void generateResetCode_guarda_codigo_de_6_digitos_con_15_minutos() {
        UserModel user = usuario("empresa@x.cl", "hash", Role.EMPRESA);
        when(userRepository.findByEmail("empresa@x.cl")).thenReturn(user);

        String code = userService.generateResetCode("empresa@x.cl");

        assertNotNull(code);
        assertTrue(code.matches("\\d{6}"), "El código debe tener 6 dígitos");
        assertEquals(code, user.getResetCode());
        assertNotNull(user.getResetCodeExpiration());
        assertTrue(user.getResetCodeExpiration().isAfter(LocalDateTime.now().plusMinutes(14)));
        assertTrue(user.getResetCodeExpiration().isBefore(LocalDateTime.now().plusMinutes(16)));
        verify(userRepository).save(user);
    }

    @Test
    void generateResetCode_usuario_inexistente_devuelve_null() {
        when(userRepository.findByEmail("nadie@x.cl")).thenReturn(null);

        assertNull(userService.generateResetCode("nadie@x.cl"));
        verify(userRepository, never()).save(any());
    }

    // ---------- resetPassword ----------

    @Test
    void resetPassword_codigo_correcto_cambia_clave_y_limpia_codigo() {
        UserModel user = usuario("empresa@x.cl", "hashViejo", Role.EMPRESA);
        user.setResetCode("123456");
        user.setResetCodeExpiration(LocalDateTime.now().plusMinutes(10));
        when(userRepository.findByEmail("empresa@x.cl")).thenReturn(user);
        when(hashService.sha1("nueva123")).thenReturn("hashNuevo");

        assertTrue(userService.resetPassword("empresa@x.cl", "123456", "nueva123"));

        assertEquals("hashNuevo", user.getPassword());
        assertNull(user.getResetCode());
        assertNull(user.getResetCodeExpiration());
        verify(userRepository).save(user);
    }

    @Test
    void resetPassword_codigo_incorrecto_devuelve_false() {
        UserModel user = usuario("empresa@x.cl", "hashViejo", Role.EMPRESA);
        user.setResetCode("123456");
        user.setResetCodeExpiration(LocalDateTime.now().plusMinutes(10));
        when(userRepository.findByEmail("empresa@x.cl")).thenReturn(user);

        assertFalse(userService.resetPassword("empresa@x.cl", "000000", "nueva123"));
        assertEquals("hashViejo", user.getPassword());
        verify(userRepository, never()).save(any());
    }

    @Test
    void resetPassword_codigo_vencido_devuelve_false() {
        UserModel user = usuario("empresa@x.cl", "hashViejo", Role.EMPRESA);
        user.setResetCode("123456");
        user.setResetCodeExpiration(LocalDateTime.now().minusMinutes(1));
        when(userRepository.findByEmail("empresa@x.cl")).thenReturn(user);

        assertFalse(userService.resetPassword("empresa@x.cl", "123456", "nueva123"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void resetPassword_clave_muy_corta_devuelve_false() {
        assertFalse(userService.resetPassword("empresa@x.cl", "123456", "123"));
        verifyNoInteractions(userRepository, hashService);
    }

    @Test
    void resetPassword_datos_nulos_devuelve_false() {
        assertFalse(userService.resetPassword(null, "123456", "nueva123"));
        assertFalse(userService.resetPassword("empresa@x.cl", null, "nueva123"));
        assertFalse(userService.resetPassword("empresa@x.cl", "123456", null));
        verifyNoInteractions(userRepository, hashService);
    }
}

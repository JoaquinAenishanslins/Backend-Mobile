package cl.duoc.corpaliv.auth.Controller;

import cl.duoc.corpaliv.auth.Service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userService)).build();
    }

    @Test
    void forgotPassword_devuelve_codigo_cuando_el_usuario_existe() throws Exception {
        when(userService.generateResetCode("empresa@x.cl")).thenReturn("482913");

        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"empresa@x.cl\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("482913"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void forgotPassword_no_devuelve_codigo_si_el_correo_no_existe() throws Exception {
        when(userService.generateResetCode("nadie@x.cl")).thenReturn(null);

        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nadie@x.cl\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").doesNotExist());
    }

    @Test
    void resetPassword_con_codigo_valido_devuelve_200() throws Exception {
        when(userService.resetPassword("empresa@x.cl", "482913", "nueva123")).thenReturn(true);

        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"empresa@x.cl\",\"code\":\"482913\",\"newPassword\":\"nueva123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Contraseña actualizada exitosamente"));
    }

    @Test
    void resetPassword_con_codigo_invalido_devuelve_400() throws Exception {
        when(userService.resetPassword(eq("empresa@x.cl"), eq("000000"), anyString())).thenReturn(false);

        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"empresa@x.cl\",\"code\":\"000000\",\"newPassword\":\"nueva123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Código inválido o expirado"));
    }
}

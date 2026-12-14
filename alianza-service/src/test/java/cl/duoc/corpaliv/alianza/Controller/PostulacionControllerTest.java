package cl.duoc.corpaliv.alianza.Controller;

import cl.duoc.corpaliv.alianza.Model.PostulacionModel;
import cl.duoc.corpaliv.alianza.Service.PostulacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PostulacionControllerTest {

    @Mock private PostulacionService postulacionService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PostulacionController(postulacionService)).build();
    }

    private PostulacionModel postulacion(long id, String email, String tipo) {
        PostulacionModel p = new PostulacionModel();
        p.setId(id);
        p.setNombre("Postulante " + id);
        p.setEmailContacto(email);
        p.setTipo(tipo);
        p.setEstado("PENDIENTE");
        return p;
    }

    @Test
    void admin_ve_todas_las_postulaciones() throws Exception {
        when(postulacionService.getAll()).thenReturn(List.of(
                postulacion(1, "vol@x.cl", "VOLUNTARIO"),
                postulacion(2, "don@x.cl", "DONANTE")));

        mockMvc.perform(get("/api/postulaciones")
                        .header("X-User-Role", "ADMIN")
                        .header("X-User-Email", "admin@corpaliv.cl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void voluntario_ve_solo_sus_postulaciones() throws Exception {
        when(postulacionService.getByEmail("vol@x.cl"))
                .thenReturn(List.of(postulacion(1, "vol@x.cl", "VOLUNTARIO")));

        mockMvc.perform(get("/api/postulaciones")
                        .header("X-User-Role", "VOLUNTARIO")
                        .header("X-User-Email", "vol@x.cl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].emailContacto").value("vol@x.cl"));
    }

    @Test
    void sin_identidad_devuelve_lista_vacia() throws Exception {
        mockMvc.perform(get("/api/postulaciones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verifyNoInteractions(postulacionService);
    }

    @Test
    void voluntario_no_puede_ver_una_postulacion_ajena_por_id() throws Exception {
        when(postulacionService.getById(2L))
                .thenReturn(Optional.of(postulacion(2, "otro@x.cl", "VOLUNTARIO")));

        mockMvc.perform(get("/api/postulaciones/2")
                        .header("X-User-Role", "VOLUNTARIO")
                        .header("X-User-Email", "vol@x.cl"))
                .andExpect(status().isNotFound());
    }

    @Test
    void voluntario_puede_ver_su_postulacion_por_id() throws Exception {
        when(postulacionService.getById(1L))
                .thenReturn(Optional.of(postulacion(1, "vol@x.cl", "VOLUNTARIO")));

        mockMvc.perform(get("/api/postulaciones/1")
                        .header("X-User-Role", "VOLUNTARIO")
                        .header("X-User-Email", "vol@x.cl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void admin_puede_ver_cualquier_postulacion_por_id() throws Exception {
        when(postulacionService.getById(2L))
                .thenReturn(Optional.of(postulacion(2, "otro@x.cl", "DONANTE")));

        mockMvc.perform(get("/api/postulaciones/2")
                        .header("X-User-Role", "ADMIN")
                        .header("X-User-Email", "admin@corpaliv.cl"))
                .andExpect(status().isOk());
    }

    @Test
    void crear_como_voluntario_fuerza_email_y_tipo_del_token() throws Exception {
        when(postulacionService.guardar(any(PostulacionModel.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/postulaciones")
                        .header("X-User-Role", "VOLUNTARIO")
                        .header("X-User-Email", "vol@x.cl")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Juan\",\"emailContacto\":\"otro@x.cl\","
                                + "\"telefono\":\"912345678\",\"cantidad\":1,"
                                + "\"fechaDisponible\":\"2026-12-20\",\"requiereOrientacion\":true,"
                                + "\"aceptaTerminos\":true,\"tipo\":\"ADMIN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.emailContacto").value("vol@x.cl"))
                .andExpect(jsonPath("$.tipo").value("VOLUNTARIO"));

        ArgumentCaptor<PostulacionModel> captor = ArgumentCaptor.forClass(PostulacionModel.class);
        verify(postulacionService).guardar(captor.capture());
        assertEquals("vol@x.cl", captor.getValue().getEmailContacto());
        assertEquals("VOLUNTARIO", captor.getValue().getTipo());
    }

    @Test
    void crear_como_donante_fuerza_tipo_donante() throws Exception {
        when(postulacionService.guardar(any(PostulacionModel.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/postulaciones")
                        .header("X-User-Role", "DONANTE")
                        .header("X-User-Email", "don@x.cl")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"María\",\"emailContacto\":\"otro@x.cl\","
                                + "\"telefono\":\"912345678\",\"cantidad\":3,"
                                + "\"fechaDisponible\":\"2026-12-20\",\"requiereOrientacion\":false,"
                                + "\"aceptaTerminos\":true,\"tipo\":\"VOLUNTARIO\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("DONANTE"));
    }

    @Test
    void crear_sin_identidad_devuelve_400() throws Exception {
        mockMvc.perform(post("/api/postulaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Juan\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(postulacionService);
    }

    @Test
    void admin_puede_aprobar_una_postulacion() throws Exception {
        PostulacionModel aprobada = postulacion(1, "vol@x.cl", "VOLUNTARIO");
        aprobada.setEstado("APROBADA");
        when(postulacionService.cambiarEstado(1L, "APROBADA"))
                .thenReturn(Optional.of(aprobada));

        mockMvc.perform(put("/api/postulaciones/1")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"APROBADA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADA"));
    }

    @Test
    void voluntario_no_puede_cambiar_el_estado() throws Exception {
        mockMvc.perform(put("/api/postulaciones/1")
                        .header("X-User-Role", "VOLUNTARIO")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"APROBADA\"}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(postulacionService);
    }

    @Test
    void estado_invalido_devuelve_400() throws Exception {
        mockMvc.perform(put("/api/postulaciones/1")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"APROBADO\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(postulacionService);
    }

    @Test
    void cambiar_estado_inexistente_devuelve_404() throws Exception {
        when(postulacionService.cambiarEstado(99L, "RECHAZADA"))
                .thenReturn(Optional.empty());

        mockMvc.perform(put("/api/postulaciones/99")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"RECHAZADA\"}"))
                .andExpect(status().isNotFound());
    }
}

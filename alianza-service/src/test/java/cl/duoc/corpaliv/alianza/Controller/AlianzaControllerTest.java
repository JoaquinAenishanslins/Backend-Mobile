package cl.duoc.corpaliv.alianza.Controller;

import cl.duoc.corpaliv.alianza.Model.AlianzaModel;
import cl.duoc.corpaliv.alianza.Service.AlianzaService;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AlianzaControllerTest {

    @Mock private AlianzaService alianzaService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AlianzaController(alianzaService)).build();
    }

    private AlianzaModel solicitud(long id, String email) {
        AlianzaModel s = new AlianzaModel();
        s.setId(id);
        s.setNombreEmpresa("Empresa " + id);
        s.setEmailContacto(email);
        s.setEstado("PENDIENTE");
        return s;
    }

    @Test
    void admin_ve_todas_las_solicitudes() throws Exception {
        when(alianzaService.getAllSolicitudes())
                .thenReturn(List.of(solicitud(1, "a@x.cl"), solicitud(2, "b@x.cl")));

        mockMvc.perform(get("/api/solicitudes")
                        .header("X-User-Role", "ADMIN")
                        .header("X-User-Email", "admin@corpaliv.cl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void empresa_ve_solo_sus_solicitudes() throws Exception {
        when(alianzaService.getSolicitudesByEmail("a@x.cl"))
                .thenReturn(List.of(solicitud(1, "a@x.cl")));

        mockMvc.perform(get("/api/solicitudes")
                        .header("X-User-Role", "EMPRESA")
                        .header("X-User-Email", "a@x.cl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].emailContacto").value("a@x.cl"));
    }

    @Test
    void sin_rol_devuelve_lista_vacia() throws Exception {
        mockMvc.perform(get("/api/solicitudes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verifyNoInteractions(alianzaService);
    }

    @Test
    void empresa_no_puede_ver_una_solicitud_ajena_por_id() throws Exception {
        when(alianzaService.getSolicitudById(2L)).thenReturn(Optional.of(solicitud(2, "b@x.cl")));

        mockMvc.perform(get("/api/solicitudes/2")
                        .header("X-User-Role", "EMPRESA")
                        .header("X-User-Email", "a@x.cl"))
                .andExpect(status().isNotFound());
    }

    @Test
    void empresa_puede_ver_su_solicitud_por_id() throws Exception {
        when(alianzaService.getSolicitudById(1L)).thenReturn(Optional.of(solicitud(1, "a@x.cl")));

        mockMvc.perform(get("/api/solicitudes/1")
                        .header("X-User-Role", "EMPRESA")
                        .header("X-User-Email", "a@x.cl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void admin_puede_ver_cualquier_solicitud_por_id() throws Exception {
        when(alianzaService.getSolicitudById(2L)).thenReturn(Optional.of(solicitud(2, "b@x.cl")));

        mockMvc.perform(get("/api/solicitudes/2")
                        .header("X-User-Role", "ADMIN")
                        .header("X-User-Email", "admin@corpaliv.cl"))
                .andExpect(status().isOk());
    }

    @Test
    void crear_como_empresa_fuerza_el_email_del_token() throws Exception {
        when(alianzaService.guardar(any(AlianzaModel.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/solicitudes")
                        .header("X-User-Role", "EMPRESA")
                        .header("X-User-Email", "a@x.cl")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreEmpresa\":\"X\",\"emailContacto\":\"otro@x.cl\","
                                + "\"telefono\":\"1\",\"cantidadTrabajadores\":1,"
                                + "\"fechaReunion\":\"2026-12-15\",\"requiereCapacitacion\":false,"
                                + "\"aceptaTerminos\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.emailContacto").value("a@x.cl"));

        ArgumentCaptor<AlianzaModel> captor = ArgumentCaptor.forClass(AlianzaModel.class);
        verify(alianzaService).guardar(captor.capture());
        assertEquals("a@x.cl", captor.getValue().getEmailContacto());
    }

    @Test
    void crear_como_admin_respeta_el_email_del_body() throws Exception {
        when(alianzaService.guardar(any(AlianzaModel.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/solicitudes")
                        .header("X-User-Role", "ADMIN")
                        .header("X-User-Email", "admin@corpaliv.cl")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreEmpresa\":\"X\",\"emailContacto\":\"empresa@x.cl\","
                                + "\"telefono\":\"1\",\"cantidadTrabajadores\":1,"
                                + "\"fechaReunion\":\"2026-12-15\",\"requiereCapacitacion\":false,"
                                + "\"aceptaTerminos\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.emailContacto").value("empresa@x.cl"));
    }
}

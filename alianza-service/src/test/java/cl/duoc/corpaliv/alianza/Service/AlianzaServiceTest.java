package cl.duoc.corpaliv.alianza.Service;

import cl.duoc.corpaliv.alianza.Model.AlianzaModel;
import cl.duoc.corpaliv.alianza.Repository.AlianzaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlianzaServiceTest {

    @Mock private AlianzaRepository alianzaRepository;
    private AlianzaService alianzaService;

    @BeforeEach
    void setUp() {
        alianzaService = new AlianzaService(alianzaRepository);
    }

    private AlianzaModel solicitud(String email) {
        AlianzaModel s = new AlianzaModel();
        s.setNombreEmpresa("Empresa " + email);
        s.setEmailContacto(email);
        s.setEstado("PENDIENTE");
        return s;
    }

    @Test
    void getAllSolicitudes_devuelve_todas() {
        when(alianzaRepository.findAll())
                .thenReturn(List.of(solicitud("a@x.cl"), solicitud("b@x.cl")));

        assertEquals(2, alianzaService.getAllSolicitudes().size());
    }

    @Test
    void getSolicitudesByEmail_filtra_por_correo() {
        when(alianzaRepository.findByEmailContactoIgnoreCase("a@x.cl"))
                .thenReturn(List.of(solicitud("a@x.cl")));

        List<AlianzaModel> resultado = alianzaService.getSolicitudesByEmail("a@x.cl");

        assertEquals(1, resultado.size());
        assertEquals("a@x.cl", resultado.get(0).getEmailContacto());
        verify(alianzaRepository).findByEmailContactoIgnoreCase("a@x.cl");
    }

    @Test
    void getSolicitudById_delega_en_repositorio() {
        when(alianzaRepository.findById(1L)).thenReturn(Optional.of(solicitud("a@x.cl")));

        assertTrue(alianzaService.getSolicitudById(1L).isPresent());
    }

    @Test
    void guardar_delega_en_repositorio() {
        AlianzaModel s = solicitud("a@x.cl");
        when(alianzaRepository.save(s)).thenReturn(s);

        assertSame(s, alianzaService.guardar(s));
    }

    @Test
    void guardar_sin_estado_aplica_PENDIENTE_por_defecto() {
        AlianzaModel s = solicitud("a@x.cl");
        s.setEstado(null);
        when(alianzaRepository.save(s)).thenReturn(s);

        AlianzaModel guardada = alianzaService.guardar(s);

        assertEquals("PENDIENTE", guardada.getEstado());
        verify(alianzaRepository).save(s);
    }

    @Test
    void guardar_con_estado_en_blanco_aplica_PENDIENTE_por_defecto() {
        AlianzaModel s = solicitud("a@x.cl");
        s.setEstado("   ");
        when(alianzaRepository.save(s)).thenReturn(s);

        assertEquals("PENDIENTE", alianzaService.guardar(s).getEstado());
    }

    @Test
    void actualizar_cambia_campos_y_guarda() {
        AlianzaModel existente = solicitud("vieja@x.cl");
        AlianzaModel cambios = solicitud("nueva@x.cl");
        cambios.setNombreEmpresa("Nueva");
        cambios.setEstado("APROBADA");

        when(alianzaRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(alianzaRepository.save(any(AlianzaModel.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<AlianzaModel> resultado = alianzaService.actualizar(1L, cambios);

        assertTrue(resultado.isPresent());
        assertEquals("Nueva", existente.getNombreEmpresa());
        assertEquals("nueva@x.cl", existente.getEmailContacto());
        assertEquals("APROBADA", existente.getEstado());
        verify(alianzaRepository).save(existente);
    }

    @Test
    void actualizar_inexistente_devuelve_vacio() {
        when(alianzaRepository.findById(99L)).thenReturn(Optional.empty());

        assertTrue(alianzaService.actualizar(99L, solicitud("a@x.cl")).isEmpty());
        verify(alianzaRepository, never()).save(any());
    }

    @Test
    void eliminar_existente_devuelve_true() {
        when(alianzaRepository.existsById(1L)).thenReturn(true);

        assertTrue(alianzaService.eliminar(1L));
        verify(alianzaRepository).deleteById(1L);
    }

    @Test
    void eliminar_inexistente_devuelve_false() {
        when(alianzaRepository.existsById(1L)).thenReturn(false);

        assertFalse(alianzaService.eliminar(1L));
        verify(alianzaRepository, never()).deleteById(any());
    }
}

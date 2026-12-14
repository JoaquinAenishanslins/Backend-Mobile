package cl.duoc.corpaliv.alianza.Service;

import cl.duoc.corpaliv.alianza.Model.PostulacionModel;
import cl.duoc.corpaliv.alianza.Repository.PostulacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostulacionServiceTest {

    @Mock private PostulacionRepository postulacionRepository;
    private PostulacionService postulacionService;

    @BeforeEach
    void setUp() {
        postulacionService = new PostulacionService(postulacionRepository);
    }

    private PostulacionModel postulacion(String email) {
        PostulacionModel p = new PostulacionModel();
        p.setNombre("Postulante " + email);
        p.setEmailContacto(email);
        p.setTipo("VOLUNTARIO");
        return p;
    }

    @Test
    void getAll_delega_en_repositorio() {
        when(postulacionRepository.findAll()).thenReturn(List.of(
                postulacion("a@x.cl"), postulacion("b@x.cl")));

        assertEquals(2, postulacionService.getAll().size());
    }

    @Test
    void getByEmail_filtra_por_correo() {
        when(postulacionRepository.findByEmailContactoIgnoreCase("a@x.cl"))
                .thenReturn(List.of(postulacion("a@x.cl")));

        List<PostulacionModel> resultado = postulacionService.getByEmail("a@x.cl");

        assertEquals(1, resultado.size());
        verify(postulacionRepository).findByEmailContactoIgnoreCase("a@x.cl");
    }

    @Test
    void getById_delega_en_repositorio() {
        when(postulacionRepository.findById(1L))
                .thenReturn(Optional.of(postulacion("a@x.cl")));

        assertTrue(postulacionService.getById(1L).isPresent());
    }

    @Test
    void guardar_delega_en_repositorio() {
        PostulacionModel p = postulacion("a@x.cl");
        when(postulacionRepository.save(p)).thenReturn(p);

        assertSame(p, postulacionService.guardar(p));
    }

    @Test
    void guardar_sin_estado_aplica_PENDIENTE_por_defecto() {
        PostulacionModel p = postulacion("a@x.cl");
        p.setEstado(null);
        when(postulacionRepository.save(p)).thenReturn(p);

        assertEquals("PENDIENTE", postulacionService.guardar(p).getEstado());
        verify(postulacionRepository).save(p);
    }

    @Test
    void guardar_con_estado_en_blanco_aplica_PENDIENTE_por_defecto() {
        PostulacionModel p = postulacion("a@x.cl");
        p.setEstado("   ");
        when(postulacionRepository.save(p)).thenReturn(p);

        assertEquals("PENDIENTE", postulacionService.guardar(p).getEstado());
    }

    @Test
    void cambiarEstado_actualiza_solo_el_estado() {
        PostulacionModel p = postulacion("a@x.cl");
        p.setEstado("PENDIENTE");
        when(postulacionRepository.findById(1L)).thenReturn(Optional.of(p));
        when(postulacionRepository.save(p)).thenReturn(p);

        Optional<PostulacionModel> resultado = postulacionService.cambiarEstado(1L, "APROBADA");

        assertTrue(resultado.isPresent());
        assertEquals("APROBADA", p.getEstado());
        assertEquals("VOLUNTARIO", p.getTipo());
        verify(postulacionRepository).save(p);
    }

    @Test
    void cambiarEstado_inexistente_devuelve_vacio() {
        when(postulacionRepository.findById(99L)).thenReturn(Optional.empty());

        assertTrue(postulacionService.cambiarEstado(99L, "RECHAZADA").isEmpty());
        verify(postulacionRepository, never()).save(any());
    }
}

package cl.duoc.corpaliv.alianza.Controller;

import cl.duoc.corpaliv.alianza.Model.PostulacionModel;
import cl.duoc.corpaliv.alianza.Service.PostulacionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Postulaciones de voluntariado y donación.
 *
 * <p>La identidad (email y rol) siempre viene de los headers que el gateway
 * inyecta desde el JWT validado. El cuerpo del cliente nunca decide el email
 * de contacto ni el tipo de postulación.</p>
 */
@RestController
@RequestMapping("/api/postulaciones")
@CrossOrigin(origins = "*")
public class PostulacionController {

    private final PostulacionService postulacionService;

    public PostulacionController(PostulacionService postulacionService) {
        this.postulacionService = postulacionService;
    }

    @GetMapping
    public ResponseEntity<List<PostulacionModel>> listar(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Email", required = false) String email) {

        if ("ADMIN".equals(role)) {
            return ResponseEntity.ok(postulacionService.getAll());
        }
        if (email != null && !email.isBlank()) {
            return ResponseEntity.ok(postulacionService.getByEmail(email));
        }
        // Sin identidad válida no se expone nada (fail closed).
        return ResponseEntity.ok(List.of());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PostulacionModel> obtenerPorId(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Email", required = false) String email) {

        return postulacionService.getById(id)
                .filter(p -> puedeVer(p, role, email))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> crear(
            @RequestBody PostulacionModel postulacion,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Email", required = false) String email) {

        if (email == null || email.isBlank() || role == null || role.isBlank()) {
            return ResponseEntity.badRequest().body("Identidad no disponible");
        }

        // El email y el tipo se fuerzan desde el token; se ignora lo que envíe el cliente.
        postulacion.setEmailContacto(email);
        postulacion.setTipo(role);

        return ResponseEntity.status(HttpStatus.CREATED).body(postulacionService.guardar(postulacion));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> cambiarEstado(
            @PathVariable Long id,
            @RequestBody Map<String, String> cambios,
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        // El gateway ya filtra por rol; se repite aquí como defensa en profundidad.
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Solo ADMIN puede cambiar el estado");
        }

        String estado = cambios.get("estado");
        if (estado == null
                || !List.of("PENDIENTE", "APROBADA", "RECHAZADA").contains(estado.toUpperCase())) {
            return ResponseEntity.badRequest().body("Estado inválido");
        }

        return postulacionService.cambiarEstado(id, estado.toUpperCase())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    private boolean puedeVer(PostulacionModel postulacion, String role, String email) {
        if ("ADMIN".equals(role)) return true;
        if (email == null || email.isBlank()) return false;
        return email.equalsIgnoreCase(postulacion.getEmailContacto());
    }
}

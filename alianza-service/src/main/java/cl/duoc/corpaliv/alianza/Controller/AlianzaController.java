package cl.duoc.corpaliv.alianza.Controller;

import cl.duoc.corpaliv.alianza.Model.AlianzaModel;
import cl.duoc.corpaliv.alianza.Service.AlianzaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/solicitudes")
@CrossOrigin(origins = "*")
public class AlianzaController {

    private final AlianzaService alianzaService;

    public AlianzaController(AlianzaService alianzaService) {
        this.alianzaService = alianzaService;
    }

    @GetMapping
    public ResponseEntity<List<AlianzaModel>> getAllSolicitudes(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Email", required = false) String email) {

        if ("ADMIN".equals(role)) {
            return ResponseEntity.ok(alianzaService.getAllSolicitudes());
        }
        if ("EMPRESA".equals(role) && email != null && !email.isBlank()) {
            return ResponseEntity.ok(alianzaService.getSolicitudesByEmail(email));
        }
        // Sin identidad válida no se expone nada (fail closed).
        return ResponseEntity.ok(List.of());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AlianzaModel> getSolicitudById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Email", required = false) String email) {

        return alianzaService.getSolicitudById(id)
                .filter(solicitud -> puedeVer(solicitud, role, email))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<AlianzaModel> crear(
            @RequestBody AlianzaModel solicitud,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Email", required = false) String email) {

        // Una EMPRESA siempre crea solicitudes a su propio nombre; se ignora
        // cualquier emailContacto enviado en el body.
        if ("EMPRESA".equals(role) && email != null && !email.isBlank()) {
            solicitud.setEmailContacto(email);
        }
        AlianzaModel guardada = alianzaService.guardar(solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(guardada);
    }

    @PutMapping("/{id}")
    public ResponseEntity<AlianzaModel> actualizarSolicitud(@PathVariable Long id, @RequestBody AlianzaModel solicitud) {
        return alianzaService.actualizar(id, solicitud)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarSolicitud(@PathVariable Long id) {
        if (alianzaService.eliminar(id)) {
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    private boolean puedeVer(AlianzaModel solicitud, String role, String email) {
        if ("ADMIN".equals(role)) return true;
        if (!"EMPRESA".equals(role) || email == null || email.isBlank()) return false;
        return email.equalsIgnoreCase(solicitud.getEmailContacto());
    }

}
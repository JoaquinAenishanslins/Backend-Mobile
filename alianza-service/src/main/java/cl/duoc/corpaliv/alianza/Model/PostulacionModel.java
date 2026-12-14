package cl.duoc.corpaliv.alianza.Model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Postulación de la comunidad (VOLUNTARIO / DONANTE).
 * Se almacena en una tabla distinta de las solicitudes de alianza para no
 * mezclar dos flujos de negocio con permisos diferentes.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "postulaciones_comunidad")
public class PostulacionModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nombre completo o de la organización que postula. */
    @Column(nullable = false)
    private String nombre;

    /** Email del titular del token (el gateway lo inyecta; el cliente no lo elige). */
    @Column(nullable = false)
    private String emailContacto;

    @Column(nullable = false)
    private String telefono;

    /** Personas que participan o ítems que se donan. */
    @Column(nullable = false)
    private int cantidad;

    @Column(nullable = false)
    private String fechaDisponible;

    @Column(nullable = false)
    private boolean requiereOrientacion;

    @Column(nullable = false)
    private boolean aceptaTerminos;

    /** Rol del titular: VOLUNTARIO o DONANTE (ADMIN también puede crear para pruebas). */
    @Column(nullable = false)
    private String tipo;

    @Column(nullable = false)
    private String estado = "PENDIENTE";
}

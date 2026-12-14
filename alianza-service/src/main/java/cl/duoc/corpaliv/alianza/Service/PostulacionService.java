package cl.duoc.corpaliv.alianza.Service;

import cl.duoc.corpaliv.alianza.Model.PostulacionModel;
import cl.duoc.corpaliv.alianza.Repository.PostulacionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class PostulacionService {

    private final PostulacionRepository postulacionRepository;

    public PostulacionService(PostulacionRepository postulacionRepository) {
        this.postulacionRepository = postulacionRepository;
    }

    public List<PostulacionModel> getAll() {
        return postulacionRepository.findAll();
    }

    public List<PostulacionModel> getByEmail(String email) {
        return postulacionRepository.findByEmailContactoIgnoreCase(email);
    }

    public Optional<PostulacionModel> getById(Long id) {
        return postulacionRepository.findById(id);
    }

    public PostulacionModel guardar(PostulacionModel postulacion) {
        if (postulacion.getEstado() == null || postulacion.getEstado().isBlank()) {
            postulacion.setEstado("PENDIENTE");
        }
        return postulacionRepository.save(postulacion);
    }

    /** Cambia solo el estado; el resto de la postulación queda intacto. */
    public Optional<PostulacionModel> cambiarEstado(Long id, String estado) {
        return postulacionRepository.findById(id).map(postulacion -> {
            postulacion.setEstado(estado);
            return postulacionRepository.save(postulacion);
        });
    }
}

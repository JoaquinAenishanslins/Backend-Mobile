package cl.duoc.corpaliv.alianza.Repository;

import cl.duoc.corpaliv.alianza.Model.PostulacionModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PostulacionRepository extends JpaRepository<PostulacionModel, Long> {

    List<PostulacionModel> findByEmailContactoIgnoreCase(String emailContacto);
}

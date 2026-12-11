package ar.edu.utn.frba.ddsi.notificaciones.models.repositories;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.Destinatario;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.MedioNotificacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DestinatarioRepository extends JpaRepository<Destinatario, Long> {

    // los destinatarios que tienen ese dato entre sus contactos; el mail se compara sin
    // importar mayusculas porque google lo devuelve en minuscula y aca puede estar cargado distinto
    @Query("SELECT d FROM Destinatario d JOIN d.contactos c " +
           "WHERE c.medioNotificacion = :medio AND LOWER(TRIM(c.identificador)) = LOWER(TRIM(:identificador))")
    List<Destinatario> findByContacto(@Param("medio") MedioNotificacion medio,
                                      @Param("identificador") String identificador);
}

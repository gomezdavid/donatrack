package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.notificaciones.dto.ContactoRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.DestinatarioRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.DestinatarioResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.MedioNotificacion;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface DestinatarioService {

    DestinatarioResponse findById(Long id);

    Pagina<DestinatarioResponse> findAll(Pageable pageable);

    List<DestinatarioResponse> findByMail(String mail);

    DestinatarioResponse create(DestinatarioRequest destinatario);

    DestinatarioResponse agregarContacto(Long id, ContactoRequest contacto);

    DestinatarioResponse setContactoPredeterminado(Long id, MedioNotificacion medioNotificacion);

    DestinatarioResponse updateContacto(Long id, ContactoRequest contactoRequest);

    DestinatarioResponse deleteContacto(Long id, MedioNotificacion medioNotificacion);

}

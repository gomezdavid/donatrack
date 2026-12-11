package ar.edu.utn.frba.ddsi.webclient.services;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.notificaciones.ContactoRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.notificaciones.ContactoResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.notificaciones.DestinatarioRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.notificaciones.DestinatarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.notificaciones.MedioNotificacion;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import ar.edu.utn.frba.ddsi.webclient.utils.MensajeError;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Arrays;
import java.util.List;

// medios de contacto del usuario logueado (donante o entidad), contra notificaciones-service.
// el id del destinatario es el mismo que el del usuario
@Service
@RequiredArgsConstructor
public class ContactoService {

    private final ClientApiCaller clientApiCaller;

    @Value("${notificaciones.service.url}")
    private String notificacionesUrl;

    // null si notificaciones no respondio; vacio si el usuario todavia no tiene destinatario
    // (por ejemplo los que se registraron antes de que anduviera el alta automatica),
    // asi igual puede cargar su primer contacto
    public DestinatarioResponse findContactos(Long usuarioId) {
        try {
            return clientApiCaller.get(uri("/destinatarios/{id}", usuarioId), DestinatarioResponse.class);
        } catch (ResourceNotFoundException e) {
            return new DestinatarioResponse(usuarioId, List.of(), null);
        }
    }

    // los medios que todavia no cargo: hay un contacto por medio
    public List<MedioNotificacion> mediosDisponibles(DestinatarioResponse destinatario) {
        List<MedioNotificacion> cargados = destinatario == null || destinatario.contactos() == null
                ? List.of()
                : destinatario.contactos().stream().map(ContactoResponse::medioNotificacion).toList();
        return Arrays.stream(MedioNotificacion.values())
                .filter(m -> !cargados.contains(m))
                .toList();
    }

    public void agregarContacto(Long usuarioId, MedioNotificacion medio, String identificador) {
        ContactoRequest contacto = new ContactoRequest(medio, identificador);
        try {
            clientApiCaller.post(uri("/destinatarios/{id}/contactos", usuarioId), contacto, DestinatarioResponse.class);
        } catch (ResourceNotFoundException e) {
            // no tenia destinatario: lo creamos con este contacto como predeterminado
            clientApiCaller.post(uri("/destinatarios"),
                    new DestinatarioRequest(usuarioId, List.of(contacto), contacto),
                    DestinatarioResponse.class);
        }
    }

    public void modificarContacto(Long usuarioId, MedioNotificacion medio, String identificador) {
        clientApiCaller.put(uri("/destinatarios/{id}/contactos", usuarioId),
                new ContactoRequest(medio, identificador), DestinatarioResponse.class);
    }

    public void eliminarContacto(Long usuarioId, MedioNotificacion medio) {
        clientApiCaller.delete(uri("/destinatarios/{id}/contactos/{medio}", usuarioId, medio));
    }

    public void marcarPredeterminado(Long usuarioId, MedioNotificacion medio) {
        clientApiCaller.put(uri("/destinatarios/{id}/contactos/{medio}", usuarioId, medio), DestinatarioResponse.class);
    }

    // el caller deja el body de la API en el mensaje de la excepcion: sacamos el
    // "message" para mostrarle al usuario el motivo real (formato invalido, etc), sin
    // detalles internos (ver MensajeError)
    public String motivo(Exception e, String porDefecto) {
        return MensajeError.paraUsuario(e, porDefecto);
    }

    private URI uri(String path, Object... variables) {
        return UriComponentsBuilder.fromUriString(notificacionesUrl)
                .path(path)
                .buildAndExpand(variables)
                .toUri();
    }
}

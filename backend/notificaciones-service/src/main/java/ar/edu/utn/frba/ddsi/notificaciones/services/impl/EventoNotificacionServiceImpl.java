package ar.edu.utn.frba.ddsi.notificaciones.services.impl;

import ar.edu.utn.frba.ddsi.notificaciones.dto.ContactoRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.DestinatarioRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionRequest;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.TipoEventoOutbox;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.EventoInvalidoException;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Evento.EventoProcesado;
import ar.edu.utn.frba.ddsi.notificaciones.models.repositories.EventosProcesadosRepository;
import ar.edu.utn.frba.ddsi.notificaciones.services.DestinatarioService;
import ar.edu.utn.frba.ddsi.notificaciones.services.EventoNotificacionService;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionesService;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@AllArgsConstructor
@Service
public class EventoNotificacionServiceImpl implements EventoNotificacionService {
    private static final Logger log = LoggerFactory.getLogger(EventoNotificacionServiceImpl.class);

    private final EventosProcesadosRepository eventosProcesadosRepository;
    private final DestinatarioService         destinatarioService;
    private final NotificacionesService       notificacionesService;
    private final ObjectMapper                mapper;

    // todo en una transaccion: si algo falla se deshace tambien la marca de procesado y el evento
    // se puede reintentar. los listeners de rabbit no tienen sesion abierta, sin esto no hay lazy loading
    @Override
    @Transactional
    public boolean procesar(String eventoId, String tipo, String origen, String payload) {
        if (eventoId == null || eventoId.isBlank())
            throw new EventoInvalidoException("el evento llego sin id (messageId), no se puede deduplicar");
        TipoEventoOutbox tipoEvento = leerTipo(tipo);

        if (eventosProcesadosRepository.existsById(eventoId)) {
            log.info("El evento {} ({}) de {} ya se habia procesado, se descarta el repetido", eventoId, tipo, origen);
            return false;
        }
        // la marca va primero y con flush: si el mismo evento llega a la vez por otro consumidor,
        // la clave primaria lo frena aca, antes de mandar el mail
        eventosProcesadosRepository.saveAndFlush(new EventoProcesado(eventoId, tipo, origen));

        switch (tipoEvento) {
            case DESTINATARIO_REGISTRADO -> registrarDestinatario(leer(payload, DestinatarioRequest.class, eventoId));
            case NOTIFICACION_SOLICITADA -> enviarNotificacion(leer(payload, NotificacionRequest.class, eventoId));
        }
        return true;
    }

    // si ya existe no se pisa: el usuario pudo haber cambiado sus contactos desde el cliente web
    private void registrarDestinatario(DestinatarioRequest req) {
        if (req.usuarioId() == null)
            throw new EventoInvalidoException("alta de destinatario sin usuarioId");
        if (req.contactos() == null || req.contactos().isEmpty() || req.contactoPredeterminado() == null)
            throw new EventoInvalidoException("alta del destinatario " + req.usuarioId() + " sin contactos");
        req.contactos().forEach(c -> validar(c, req.usuarioId()));
        validar(req.contactoPredeterminado(), req.usuarioId());

        destinatarioService.create(req);
    }

    // si el destinatario todavia no existe enviar tira ResourceNotFoundException: el listener la
    // reintenta (puede estar llegando su alta) y si no aparece el evento termina en la dlq
    private void enviarNotificacion(NotificacionRequest req) {
        if (req.destinatarioId() == null)
            throw new EventoInvalidoException("notificacion sin destinatarioId");
        if (req.mensaje() == null || req.mensaje().isBlank())
            throw new EventoInvalidoException("notificacion para " + req.destinatarioId() + " sin mensaje");

        notificacionesService.enviar(req);
    }

    private void validar(ContactoRequest contacto, Long usuarioId) {
        if (contacto == null || contacto.medioNotificacion() == null
                || contacto.identificador() == null || contacto.identificador().isBlank())
            throw new EventoInvalidoException("el destinatario " + usuarioId + " tiene un contacto incompleto");
    }

    private TipoEventoOutbox leerTipo(String tipo) {
        if (tipo == null)
            throw new EventoInvalidoException("el evento llego sin tipo");
        try {
            return TipoEventoOutbox.valueOf(tipo);
        } catch (IllegalArgumentException e) {
            throw new EventoInvalidoException("tipo de evento desconocido: " + tipo);
        }
    }

    private <T> T leer(String payload, Class<T> clase, String eventoId) {
        if (payload == null || payload.isBlank())
            throw new EventoInvalidoException("el evento " + eventoId + " llego sin payload");
        try {
            return mapper.readValue(payload, clase);
        } catch (JacksonException e) {
            throw new EventoInvalidoException("el payload del evento " + eventoId + " no es un "
                    + clase.getSimpleName() + " valido: " + e.getOriginalMessage(), e);
        }
    }
}

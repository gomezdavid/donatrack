package ar.edu.utn.frba.ddsi.notificaciones.services.impl;

import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.notificaciones.mappers.NotificacionMapper;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.Contacto;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.Destinatario;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.MedioNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion.EstadoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.NotificadorInterface;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.NotificadorMail;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.NotificadorSMS;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.NotificadorWhatsapp;
import ar.edu.utn.frba.ddsi.notificaciones.models.repositories.DestinatarioRepository;
import ar.edu.utn.frba.ddsi.notificaciones.models.repositories.NotificacionesRepository;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionesService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class NotificacionesServiceImpl implements NotificacionesService {
    private static final Logger log = LoggerFactory.getLogger(NotificacionesServiceImpl.class);

    private final NotificacionesRepository notificacionesRepository;
    private final DestinatarioRepository   destinatarioRepository;

    private final NotificadorMail     notificadorMail;
    private final NotificadorSMS      notificadorSMS;
    private final NotificadorWhatsapp notificadorWhatsapp;

    private final List<Long> adminDestinatarioIds;

    public NotificacionesServiceImpl(
            NotificacionesRepository notificacionesRepository,
            DestinatarioRepository destinatarioRepository,
            NotificadorMail notificadorMail,
            NotificadorSMS notificadorSMS,
            NotificadorWhatsapp notificadorWhatsapp,
            @Value("${donatrack.admins.destinatario-ids:}") String adminDestinatarioIdsCsv
    ) {
        this.notificacionesRepository = notificacionesRepository;
        this.destinatarioRepository = destinatarioRepository;
        this.notificadorMail = notificadorMail;
        this.notificadorSMS = notificadorSMS;
        this.notificadorWhatsapp = notificadorWhatsapp;
        this.adminDestinatarioIds = adminDestinatarioIdsCsv.isBlank()
                ? List.of()
                : Arrays.stream(adminDestinatarioIdsCsv.split(",")).map(String::trim).map(Long::parseLong).toList();
    }

    // transaccional: los listeners de rabbit no tienen la sesion abierta (open-in-view es solo para http)
    // y sin esto leer los contactos del destinatario tiraba LazyInitializationException
    @Override
    @Transactional
    public NotificacionResponse enviar(NotificacionRequest pedido) {
        Destinatario destinatario = getDestinatario(pedido.destinatarioId());
        Notificacion notificacion = new Notificacion(pedido.mensaje(), destinatario);
        notificacion.setAsunto(pedido.asunto());
        notificacion.actualizarEstado(EstadoNotificacion.ENPROCESO, "encolada para envio");

        NotificadorInterface notificador = elegirNotificador(destinatario.getMedioNotificacionPredeterminado());
        try {
            notificador.Notificar(notificacion);
            notificacion.actualizarEstado(EstadoNotificacion.ENVIADA, "Notificación enviada correctamente");
        } catch (Exception excepcion) {
            // sin credenciales de gmail/twilio (o si el proveedor falla) el envio no sale, pero no se cae nada
            log.warn("No se pudo enviar la notificacion al destinatario {} por {}: {}",
                    destinatario.getId(), destinatario.getMedioNotificacionPredeterminado(), excepcion.getMessage());
            notificacion.actualizarEstado(EstadoNotificacion.CANCELADA, "Error al enviar: " + excepcion.getMessage());
        }

        notificacionesRepository.save(notificacion);
        return mapearRespuesta(notificacion);
    }

    @Override
    @Transactional
    public void enviarAdmins(String mensaje) {
        adminDestinatarioIds.forEach(id -> enviar(new NotificacionRequest(id, mensaje)));
    }

    @Override
    public NotificacionResponse findById(Long id) {
        return notificacionesRepository.findById(id).map(this::mapearRespuesta).orElseThrow(() -> new NoSuchElementException("Notificacion no existe"));
    }

    @Override
    public Pagina<NotificacionResponse> findAll(
            Pageable pageable,
            Long destinatarioId
    ) {
        // con destinatarioId cada usuario ve solo las suyas (es lo que usa el cliente web)
        Page<Notificacion> notificaciones = destinatarioId == null
                ? notificacionesRepository.findAll(pageable)
                : notificacionesRepository.findByDestinatario_Id(destinatarioId, pageable);
        return Pagina.toDTO(new Pagina<>(notificaciones), NotificacionMapper::toResponse);
    }

    private NotificadorInterface elegirNotificador(MedioNotificacion medio) {
        return switch (medio) {
            case EMAIL    -> notificadorMail;
            case SMS      -> notificadorSMS;
            case WHATSAPP -> notificadorWhatsapp;
        };
    }

    private Destinatario getDestinatario(Long id){
        return destinatarioRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("el destinatario no es"));
    }

    private NotificacionResponse mapearRespuesta(Notificacion notificacion) {
        Contacto contacto = notificacion.getDestinatario() != null
                ? notificacion.getDestinatario().getContactoPredeterminado()
                : null;
        return new NotificacionResponse(
                notificacion.getId(),
                contacto != null ? contacto.getMedioNotificacion() : null,
                contacto != null ? contacto.getIdentificador() : null,
                notificacion.getMensaje(),
                notificacion.getEstadoNotificacion(),
                notificacion.getFecha()
        );
    }
}

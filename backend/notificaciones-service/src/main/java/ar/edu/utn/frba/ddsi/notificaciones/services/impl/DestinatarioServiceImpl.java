package ar.edu.utn.frba.ddsi.notificaciones.services.impl;

import ar.edu.utn.frba.ddsi.notificaciones.dto.ContactoRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.DestinatarioRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.DestinatarioResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.notificaciones.mappers.DestinatarioMapper;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.Contacto;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.Destinatario;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.MedioNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.repositories.DestinatarioRepository;
import ar.edu.utn.frba.ddsi.notificaciones.models.repositories.NotificacionesRepository;
import ar.edu.utn.frba.ddsi.notificaciones.services.DestinatarioService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@AllArgsConstructor
@Service
public class DestinatarioServiceImpl implements DestinatarioService {

    private final DestinatarioRepository   destinatarioRepository;
    private final NotificacionesRepository notificacionesRepository;

    @Override
    public DestinatarioResponse findById(Long id) {
        Destinatario destinatario = getDestinatario(id);
        destinatario.acomodarPredeterminado();
        return DestinatarioMapper.toResponse(destinatario);
    }

    @Override
    public Pagina<DestinatarioResponse> findAll(Pageable pageable) {
        Page<Destinatario> destinatarios = destinatarioRepository.findAll(pageable);
        return Pagina.toDTO(new Pagina<>(destinatarios), DestinatarioMapper::toResponse);
    }

    // lo usa el servicio de autenticacion para el login con google: el mail de la cuenta
    // de google se busca entre los contactos, que es donde estan los mails de donantes y entidades
    @Override
    public List<DestinatarioResponse> findByMail(String mail) {
        return destinatarioRepository.findByContacto(MedioNotificacion.EMAIL, mail).stream()
                .map(DestinatarioMapper::toResponse)
                .toList();
    }

    @Override
    public DestinatarioResponse create(DestinatarioRequest destinatario) {
        // si ya existe (por ejemplo un reintento de donaciones) devolvemos el que hay
        // en vez de pisarle los contactos que haya cargado el usuario
        var existente = destinatarioRepository.findById(destinatario.usuarioId());
        if (existente.isPresent()) return findById(destinatario.usuarioId());

        List<Contacto> contactos = new ArrayList<>(destinatario.contactos().stream().map(this::createContacto).toList());
        Contacto predeterminado = createContacto(destinatario.contactoPredeterminado());
        if (contactos.stream().noneMatch(c -> c.mismoMedio(predeterminado)))
            contactos.add(predeterminado);

        Destinatario nuevoDestinatario = new Destinatario(contactos, predeterminado.getMedioNotificacion());
        nuevoDestinatario.setId(destinatario.usuarioId());
        destinatarioRepository.save(nuevoDestinatario);
        return DestinatarioMapper.toResponse(nuevoDestinatario);
    }

    @Override
    public DestinatarioResponse agregarContacto(Long id, ContactoRequest contacto) {
        Destinatario destinatario = getDestinatario(id);
        Contacto nuevoContacto = createContacto(contacto);
        destinatario.agregarContacto(nuevoContacto);
        destinatarioRepository.save(destinatario);
        return DestinatarioMapper.toResponse(destinatario);
    }

    @Override
    public DestinatarioResponse setContactoPredeterminado(Long id, MedioNotificacion medioNotificacion) {
        Destinatario destinatario = getDestinatario(id);
        destinatario.setContactoPredeterminado(medioNotificacion);

        destinatarioRepository.save(destinatario);
        return DestinatarioMapper.toResponse(destinatario);
    }

    @Override
    public DestinatarioResponse updateContacto(Long id, ContactoRequest contactoRequest) {
        Destinatario destinatario = getDestinatario(id);
        Contacto contacto = createContacto(contactoRequest);

        destinatario.updateContacto(contacto);
        destinatarioRepository.save(destinatario);
        return DestinatarioMapper.toResponse(destinatario);
    }

    @Override
    public DestinatarioResponse deleteContacto(Long id, MedioNotificacion medioNotificacion) {
        Destinatario destinatario = getDestinatario(id);
        destinatario.eliminarContacto(medioNotificacion);
        destinatarioRepository.save(destinatario);
        return DestinatarioMapper.toResponse(destinatario);
    }

    private Destinatario getDestinatario(Long id) {
        return destinatarioRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Destinatario no encontrado"));
    }

    private Contacto createContacto(ContactoRequest contactoRequest) {
        Contacto contacto = new Contacto(
                contactoRequest.medioNotificacion(),
                normalizar(contactoRequest.medioNotificacion(), contactoRequest.identificador())
        );
        // antes se llamaba a esValido pero nadie miraba lo que devolvia, y se
        // guardaba cualquier cosa como telefono o mail
        if (!Contacto.esValido(contacto))
            throw new BadRequestException(contacto.getMedioNotificacion() == MedioNotificacion.EMAIL
                    ? "El mail no tiene un formato válido. Ej: nombre@correo.com"
                    : "El teléfono tiene que tener el código de país y de área, solo números. Ej: +5491155556666");
        return contacto;
    }

    // para telefonos sacamos espacios, guiones y parentesis: "+54 9 11 5555-6666" vale
    private String normalizar(MedioNotificacion medio, String identificador) {
        if (identificador == null) return null;
        String limpio = identificador.trim();
        if (medio == MedioNotificacion.SMS || medio == MedioNotificacion.WHATSAPP)
            limpio = limpio.replaceAll("[\\s\\-()]", "");
        return limpio;
    }
}

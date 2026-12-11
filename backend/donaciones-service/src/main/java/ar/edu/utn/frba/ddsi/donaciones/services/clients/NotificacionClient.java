package ar.edu.utn.frba.ddsi.donaciones.services.clients;

import ar.edu.utn.frba.ddsi.donaciones.dto.clients.MensajeRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.clients.NewDestinatarioRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.ContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.TipoEventoOutbox;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.donaciones.services.outbox.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

// ya no le pegamos por http a notificaciones: cada aviso queda como evento en el outbox, dentro
// de la transaccion del cambio que lo genera, y el relay lo publica en rabbit (documentacion/outbox.md).
// por eso todos los que llaman a esta clase tienen que estar en una transaccion
@Component
@RequiredArgsConstructor
public class NotificacionClient {
    private final OutboxService outbox;

    // donde entra el usuario (el cliente web), para los links de los mails
    @Value("${donatrack.cliente-web.url:http://localhost:8084}")
    private String clienteWebUrl;

    public void NuevoDestinatario(Usuario dest, List<ContactoDTO> contactos){
        NewDestinatarioRequest req = new NewDestinatarioRequest(
                dest.getId(),
                contactos,
                contactos.getFirst()
        );
        outbox.registrar(TipoEventoOutbox.DESTINATARIO_REGISTRADO, dest.getId(), req);
    }

    // antes el mensaje decia la descripcion de la donacion como si fuera la necesidad
    public void NotificarAsignacion(
            Long donanteId,
            Long beneficiarioId,
            SubDonacion subDonacion
    ) {
        var necesidad = subDonacion.getPedido() != null ? subDonacion.getPedido().getNecesidad() : null;
        String mensaje = necesidad == null
                ? "Se asignaron " + subDonacion.cantidadYNombre() + " de tu donación \"" + subDonacion.getDonacion().getDescripcion() + "\""
                : "Se asignaron " + subDonacion.cantidadYNombre() + " a la necesidad \"" + necesidad.getDescripcion()
                        + "\" de " + necesidad.getBeneficiario().getRazonSocial();

        enviarMensaje(donanteId, "Se asignó una donación", mensaje);
        enviarMensaje(beneficiarioId, "Se asignó una donación", mensaje);
    }

    // el usuario del donante es @Transient y en el job de inactividad viene en null: como el id
    // del donante es el mismo que el de su usuario, usamos ese
    public void NotificarInactividad(Donante donante) {
        long cantidadDias = ChronoUnit.DAYS.between(donante.getUltimaDonacionRealizada(), LocalDate.now());

        String string = "hace " + cantidadDias + " días no realizas una donación, vuelve a hacerla para completar misiones y ayudar a los necesitados";
        enviarMensaje(donante.getId(), "Te extrañamos en DonaTrack", string);
    }

    public void NotificarRecepcion(SubDonacion subDonacion) {
        String beneficiario = subDonacion.getPedido().getNecesidad().getBeneficiario().getRazonSocial();

        String string = beneficiario + " recibió correctamente tu donación de " + subDonacion.cantidadYNombre();
        enviarMensaje(subDonacion.getDonacion().getDonante().getId(), "Tu donación fue entregada", string);
    }

    // alta en el deposito por el admin: el link antes apuntaba a la API (8080) y no
    // decia con que usuario entrar
    public void NotificarBienvenida(Donante donante) {
        Usuario usuario = donante.getUsuario();
        enviarMensaje(usuario.getId(), "Bienvenido a DonaTrack",
                "Bienvenido a DonaTrack. Ya podés seguir tus donaciones en " + clienteWebUrl + "/acceso/login"
                        + " con el usuario " + usuario.getUsername() + " y la contraseña temporal " + usuario.getContrasena()
                        + ". Cambiala desde Mis datos cuando entres."
        );
    }

    public void NotificarCredencialesTemporales(Donante donante) {
        Usuario usuario = donante.getUsuario();
        String mensaje = "Bienvenido a DonaTrack. Tu usuario es " + usuario.getUsername()
                + " y tu contraseña temporal es " + usuario.getContrasena()
                + ". Entrá en " + clienteWebUrl + "/acceso/login y cambiala desde Mis datos.";
        enviarMensaje(usuario.getId(), "Bienvenido a DonaTrack", mensaje);
    }

    private void enviarMensaje(Long destinatarioId, String asunto, String mensaje) {
        outbox.registrar(TipoEventoOutbox.NOTIFICACION_SOLICITADA, destinatarioId,
                new MensajeRequest(destinatarioId, mensaje, asunto));
    }
}

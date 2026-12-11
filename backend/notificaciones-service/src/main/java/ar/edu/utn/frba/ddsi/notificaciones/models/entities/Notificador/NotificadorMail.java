package ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.externos.EnviadorMail;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class NotificadorMail implements NotificadorInterface {

    private final EnviadorMail enviadorMail;

    @Override
    public void Notificar(Notificacion notificacion) {
        String para = notificacion.getDestinatario().getContactoPredeterminado().getIdentificador();
        String asunto = notificacion.getAsunto() != null && !notificacion.getAsunto().isBlank()
                ? notificacion.getAsunto()
                : "Notificación - Sistema de Donaciones";
        enviadorMail.enviar(para, asunto, notificacion.getMensaje());
    }
}

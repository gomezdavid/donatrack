package ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.externos.EnviadorWhatsapp;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class NotificadorWhatsapp implements NotificadorInterface {

    private final EnviadorWhatsapp enviadorWhatsapp;

    @Override
    public void Notificar(Notificacion notificacion) {
        String para = notificacion.getDestinatario().getContactoPredeterminado().getIdentificador();
        enviadorWhatsapp.enviar(para, notificacion.getMensaje());
    }
}

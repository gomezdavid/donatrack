package ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.externos.EnviadorSMS;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class NotificadorSMS implements NotificadorInterface {

    private final EnviadorSMS enviadorSMS;

    @Override
    public void Notificar(Notificacion notificacion) {
        String para = notificacion.getDestinatario().getContactoPredeterminado().getIdentificador();
        enviadorSMS.enviar(para, notificacion.getMensaje());
    }
}

package ar.edu.utn.frba.ddsi.notificaciones;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion.EstadoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion.HistorialNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion.Notificacion;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

public class NotificacionesServiceApplicationTests {

    @Test
    void comprobarEstadoDeNotificacionEnviada(){
        /*
        Notificacion notificacion = new Notificacion(
                null, "Hola",
                null,
                EstadoNotificacion.PENDIENTE,
                new ArrayList<HistorialNotificacion>(),
                LocalDateTime.now()
        );

        notificacion.actualizarEstado(EstadoNotificacion.ENVIADA, "se envio");


        assertEquals(EstadoNotificacion.ENVIADA, notificacion.getEstadoNotificacion());
        assertFalse(notificacion.getHistorialEstados().isEmpty());
        assertEquals(EstadoNotificacion.ENVIADA, notificacion.getHistorialEstados().getLast().getEstado());

         */
    }
}

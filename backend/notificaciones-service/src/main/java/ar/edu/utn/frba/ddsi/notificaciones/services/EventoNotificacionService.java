package ar.edu.utn.frba.ddsi.notificaciones.services;

public interface EventoNotificacionService {

    // procesa un evento que llego por rabbit desde el outbox de otro servicio. devuelve false si
    // ya se habia procesado (llego repetido) y no se hizo nada
    boolean procesar(String eventoId, String tipo, String origen, String payload);
}

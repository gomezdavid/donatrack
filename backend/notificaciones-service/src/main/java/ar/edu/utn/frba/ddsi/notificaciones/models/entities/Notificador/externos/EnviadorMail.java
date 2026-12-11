package ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.externos;

public interface EnviadorMail {
    void enviar(String para, String asunto, String cuerpo);
}

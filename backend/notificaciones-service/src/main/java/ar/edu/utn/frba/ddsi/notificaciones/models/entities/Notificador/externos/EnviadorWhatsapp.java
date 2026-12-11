package ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.externos;

public interface EnviadorWhatsapp {
    void enviar(String para, String cuerpo);
}

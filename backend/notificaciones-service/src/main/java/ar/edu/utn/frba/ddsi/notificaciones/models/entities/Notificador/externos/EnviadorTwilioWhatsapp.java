package ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.externos;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class EnviadorTwilioWhatsapp implements EnviadorWhatsapp {

    private static final String PREFIJO_WHATSAPP = "whatsapp:";

    private final String numeroRemitente;

    public EnviadorTwilioWhatsapp(
            @Value("${twilio.account-sid}") String cuentaSid,
            @Value("${twilio.auth-token}") String tokenAutenticacion,
            @Value("${twilio.whatsapp.numero-remitente}") String numeroRemitente
    ) {
        this.numeroRemitente = numeroRemitente;
        Twilio.init(cuentaSid, tokenAutenticacion);
    }

    @Override
    public void enviar(String para, String cuerpo) {
        Message.creator(
                new PhoneNumber(PREFIJO_WHATSAPP + para),
                new PhoneNumber(PREFIJO_WHATSAPP + numeroRemitente),
                cuerpo
        ).create();
    }
}

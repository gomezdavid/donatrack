package ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.externos;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class EnviadorTwilioSMS implements EnviadorSMS {

    private final String numeroRemitente;

    public EnviadorTwilioSMS(
            @Value("${twilio.account-sid}") String cuentaSid,
            @Value("${twilio.auth-token}") String tokenAutenticacion,
            @Value("${twilio.numero-remitente}") String numeroRemitente
    ) {
        this.numeroRemitente = numeroRemitente;
        Twilio.init(cuentaSid, tokenAutenticacion);
    }

    @Override
    public void enviar(String para, String cuerpo) {
        Message.creator(
                new PhoneNumber(para),
                new PhoneNumber(numeroRemitente),
                cuerpo
        ).create();
    }
}

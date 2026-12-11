package ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.externos;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

@Component
public class EnviadorMailJava implements EnviadorMail {

    private final JavaMailSender javaMailSender;
    private final String direccionRemitente;

    public EnviadorMailJava(
            JavaMailSender javaMailSender,
            @Value("${mail.from}") String direccionRemitente
    ) {
        this.javaMailSender = javaMailSender;
        this.direccionRemitente = direccionRemitente;
    }

    @Override
    public void enviar(String para, String asunto, String cuerpo) {
        try {
            MimeMessage mensaje = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
            helper.setFrom(direccionRemitente);
            helper.setTo(para);
            helper.setSubject(asunto);
            // va el texto plano y la version con formato: el cliente de correo muestra la que soporte
            helper.setText(cuerpo, armarHtml(asunto, cuerpo));
            javaMailSender.send(mensaje);
        } catch (MessagingException e) {
            throw new IllegalStateException("No se pudo armar el mail: " + e.getMessage(), e);
        }
    }

    // el mensaje se escapa porque trae nombres cargados por los usuarios
    private String armarHtml(String asunto, String cuerpo) {
        String texto = HtmlUtils.htmlEscape(cuerpo)
                .replaceAll("(https?://[^\\s<]*[^\\s<.,;:!?)])", "<a href=\"$1\" style=\"color:#4E7A25;\">$1</a>")
                .replace("\n", "<br>");

        return """
                <div style="margin:0;padding:24px 12px;background:#F3F5F0;font-family:Arial,Helvetica,sans-serif;">
                  <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="max-width:560px;margin:0 auto;background:#FFFFFF;border-radius:10px;overflow:hidden;">
                    <tr>
                      <td style="background:#4E7A25;padding:18px 28px;color:#FFFFFF;font-size:20px;font-weight:bold;">DonaTrack</td>
                    </tr>
                    <tr>
                      <td style="padding:28px;">
                        <h1 style="margin:0 0 14px;font-size:20px;color:#1F2A14;">%s</h1>
                        <p style="margin:0;font-size:15px;line-height:1.6;color:#333333;">%s</p>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:16px 28px;background:#FAFBF8;border-top:1px solid #E4E8DD;font-size:12px;color:#777777;">
                        Recibiste este mail porque tenés una cuenta en DonaTrack.
                      </td>
                    </tr>
                  </table>
                </div>
                """.formatted(HtmlUtils.htmlEscape(asunto), texto);
    }
}

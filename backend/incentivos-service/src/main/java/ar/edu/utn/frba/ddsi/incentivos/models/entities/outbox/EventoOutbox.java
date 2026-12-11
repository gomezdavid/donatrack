package ar.edu.utn.frba.ddsi.incentivos.models.entities.outbox;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

// un aviso para notificaciones que todavia hay que publicar en rabbit. se guarda en la misma
// transaccion que el cambio que lo genera: o quedan los dos o no queda ninguno.
// es la misma tabla que en donaciones (cada servicio tiene la suya, en su propia base)
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "outbox_eventos", indexes = {
        @Index(name = "idx_outbox_estado_proximo", columnList = "estado, proximo_intento, id"),
        @Index(name = "idx_outbox_agregado_estado", columnList = "agregado, estado, id")
})
public class EventoOutbox {
    private static final int LARGO_MAXIMO_ERROR = 1000;

    // el autoincremental marca el orden en que se publican
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // viaja como messageId: notificaciones lo usa para no procesar dos veces el mismo evento
    @Column(name = "evento_id", nullable = false, unique = true, length = 36)
    private String eventoId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 40)
    private TipoEventoOutbox tipo;

    // a quien se refiere (destinatario:42): los eventos de un mismo agregado salen en orden
    @Column(name = "agregado", nullable = false, length = 60)
    private String agregado;

    @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoEventoOutbox estado;

    @Column(name = "intentos", nullable = false)
    private int intentos;

    @Column(name = "proximo_intento", nullable = false)
    private LocalDateTime proximoIntento;

    @Column(name = "ultimo_error", length = LARGO_MAXIMO_ERROR)
    private String ultimoError;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_envio")
    private LocalDateTime fechaEnvio;

    public static EventoOutbox nuevo(TipoEventoOutbox tipo, String agregado, String payload) {
        LocalDateTime ahora = LocalDateTime.now();
        EventoOutbox evento = new EventoOutbox();
        evento.eventoId = UUID.randomUUID().toString();
        evento.tipo = tipo;
        evento.agregado = agregado;
        evento.payload = payload;
        evento.estado = EstadoEventoOutbox.PENDIENTE;
        evento.intentos = 0;
        evento.proximoIntento = ahora;
        evento.fechaCreacion = ahora;
        return evento;
    }

    public void marcarEnviado(LocalDateTime ahora) {
        estado = EstadoEventoOutbox.ENVIADO;
        fechaEnvio = ahora;
        ultimoError = null;
    }

    // espera exponencial (base, 2*base, 4*base... hasta el maximo). al agotar los intentos
    // queda FALLIDO y el relay no lo vuelve a tomar solo
    public void registrarFallo(String error, LocalDateTime ahora, int maxIntentos,
                               Duration esperaBase, Duration esperaMaxima) {
        intentos++;
        ultimoError = recortar(error);
        if (intentos >= maxIntentos) {
            estado = EstadoEventoOutbox.FALLIDO;
            return;
        }
        proximoIntento = ahora.plus(espera(intentos, esperaBase, esperaMaxima));
    }

    public boolean fallido() {
        return estado == EstadoEventoOutbox.FALLIDO;
    }

    static Duration espera(int intentos, Duration base, Duration maxima) {
        // el tope del exponente evita el overflow con muchos intentos
        long factor = 1L << Math.min(Math.max(intentos - 1, 0), 20);
        Duration espera = base.multipliedBy(factor);
        return espera.compareTo(maxima) > 0 ? maxima : espera;
    }

    private static String recortar(String error) {
        if (error == null) return null;
        return error.length() <= LARGO_MAXIMO_ERROR ? error : error.substring(0, LARGO_MAXIMO_ERROR);
    }
}

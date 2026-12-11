package ar.edu.utn.frba.ddsi.donaciones.outbox;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.EstadoEventoOutbox;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.EventoOutbox;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.TipoEventoOutbox;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.outbox.EventosOutboxRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.outbox.PendienteOutbox;
import jakarta.persistence.LockModeType;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

// corre las consultas del EventosOutboxRepository (las de sus @Query) contra una base h2 en modo
// mysql, con el dialecto de mysql: asi se valida el JPQL y que salga el FOR UPDATE SKIP LOCKED
public class EventosOutboxQueriesTest {

    private SessionFactory sessionFactory;

    @BeforeEach
    void setUp() {
        sessionFactory = new Configuration()
                .addAnnotatedClass(EventoOutbox.class)
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:outbox;MODE=MySQL;DB_CLOSE_DELAY=-1")
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.dialect", "org.hibernate.dialect.MySQLDialect")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .buildSessionFactory();

        sessionFactory.inTransaction(s -> {
            s.persist(EventoOutbox.nuevo(TipoEventoOutbox.DESTINATARIO_REGISTRADO, "destinatario:1", "{}"));
            s.persist(EventoOutbox.nuevo(TipoEventoOutbox.NOTIFICACION_SOLICITADA, "destinatario:1", "{}"));
            s.persist(EventoOutbox.nuevo(TipoEventoOutbox.NOTIFICACION_SOLICITADA, "destinatario:2", "{}"));
        });
    }

    @AfterEach
    void tearDown() {
        sessionFactory.close();
    }

    @Test
    void tomaLosPendientesEnOrdenYBloqueados() throws NoSuchMethodException {
        String jpql = query("tomarPendientes", EstadoEventoOutbox.class, LocalDateTime.class, Pageable.class);

        List<EventoOutbox> lote = sessionFactory.fromTransaction(s -> s.createQuery(jpql, EventoOutbox.class)
                .setParameter("estado", EstadoEventoOutbox.PENDIENTE)
                .setParameter("ahora", LocalDateTime.now().plusSeconds(1))
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .setHint("jakarta.persistence.lock.timeout", "-2")
                .setMaxResults(2)
                .getResultList());

        assertEquals(List.of(1L, 2L), lote.stream().map(EventoOutbox::getId).toList());
    }

    @Test
    void listaLosPendientesDeCadaAgregado() throws NoSuchMethodException {
        String jpql = query("findPendientesDeAgregados", EstadoEventoOutbox.class, Collection.class, Long.class);

        List<PendienteOutbox> pendientes = sessionFactory.fromTransaction(s -> s.createQuery(jpql, PendienteOutbox.class)
                .setParameter("estado", EstadoEventoOutbox.PENDIENTE)
                .setParameter("agregados", Set.of("destinatario:1"))
                .setParameter("hastaId", 3L)
                .getResultList());

        assertEquals(List.of(new PendienteOutbox("destinatario:1", 1L), new PendienteOutbox("destinatario:1", 2L)),
                pendientes.stream().sorted((a, b) -> a.id().compareTo(b.id())).toList());
    }

    @Test
    void borraSoloLosEnviadosViejos() throws NoSuchMethodException {
        String jpql = query("borrarEnviadosAntesDe", EstadoEventoOutbox.class, LocalDateTime.class);
        sessionFactory.inTransaction(s -> s.find(EventoOutbox.class, 1L).marcarEnviado(LocalDateTime.now().minusDays(10)));
        sessionFactory.inTransaction(s -> s.find(EventoOutbox.class, 2L).marcarEnviado(LocalDateTime.now()));

        int borrados = sessionFactory.fromTransaction(s -> s.createMutationQuery(jpql)
                .setParameter("estado", EstadoEventoOutbox.ENVIADO)
                .setParameter("limite", LocalDateTime.now().minusDays(7))
                .executeUpdate());

        assertEquals(1, borrados);
    }

    private String query(String metodo, Class<?>... parametros) throws NoSuchMethodException {
        return EventosOutboxRepository.class.getMethod(metodo, parametros).getAnnotation(Query.class).value();
    }
}

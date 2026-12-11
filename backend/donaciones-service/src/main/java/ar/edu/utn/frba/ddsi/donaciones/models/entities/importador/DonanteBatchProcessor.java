package ar.edu.utn.frba.ddsi.donaciones.models.entities.importador;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.donaciones.dto.importador.ImportacionConfirmResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.ContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.TipoContacto;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.DonantesRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.AuthClient;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.IncentivoClient;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.NotificacionClient;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.*;
import java.util.stream.Collectors;

@AllArgsConstructor
@Component
public class DonanteBatchProcessor {
    private static final Logger log = LoggerFactory.getLogger(DonanteBatchProcessor.class);

    private final DonantesRepository donantesRepository;
    private final AuthClient          authClient;
    private final ImportadorInterface importador;

    private final NotificacionClient notificacionClient;
    private final IncentivoClient    incentivoClient;
    private final ThreadPoolTaskExecutor avisosImportacionExecutor;


    @Transactional
    public ImportacionConfirmResponse procesarBatch(List<Donante> donantes) {
        List<String> emails = donantes.stream().map(Donante::getMail).toList();

        // si en la base hay dos donantes con el mismo mail nos quedamos con uno (sino toMap tira excepcion)
        Map<String, Donante> existentesPorEmail = donantesRepository
                .findByMailIn(emails)
                .stream()
                .collect(Collectors.toMap(Donante::getMail, d -> d, (a, b) -> a, HashMap::new));

        // set para no guardar dos veces el mismo donante si el mail se repite en el lote
        Set<Donante> entrantes = new LinkedHashSet<>();
        List<Donante> nuevos = new ArrayList<>();

        for (Donante don : donantes) {
            Donante existente = existentesPorEmail.get(don.getMail());
            if (existente != null) {
                importador.actualizarDonante(existente, don);
                entrantes.add(existente);
            } else {
                nuevos.add(don);
                entrantes.add(don);
                // si el mail aparece otra vez en el archivo, esa fila actualiza a este en vez de crear otro usuario
                existentesPorEmail.put(don.getMail(), don);

                // en auth se crea el usuario con la MISMA clave temporal que despues se manda por mail
                // (la de don.getUsuario()), y el id que devuelve auth pasa a ser el id del donante
                UsuarioResponse creado = authClient.crearUsuario(
                        new UsuarioRequest(don.getMail(), don.getUsuario().getContrasena()),
                        Rol.DONANTE, List.of());
                don.setId(creado.id());
                // el alta en notificaciones, el mail con las credenciales y el alta en incentivos usan
                // el id del Usuario (no el del donante): sin esto salen con id null y no llegan
                don.getUsuario().setId(creado.id());
            }

        }
        donantesRepository.saveAll(entrantes);

        // el alta del destinatario y el mail con las credenciales van al outbox en esta misma
        // transaccion: si la importacion hace rollback no sale ningun aviso, y si hace commit salen todos
        nuevos.forEach(this::avisarNotificaciones);

        // el alta en incentivos sigue siendo http: sale recien despues del commit y en otros hilos,
        // asi la importacion no la espera y si hay rollback no se avisa nada
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                nuevos.forEach(d -> avisosImportacionExecutor.execute(() -> avisarIncentivos(d)));
            }
        });

        return new ImportacionConfirmResponse(nuevos.size(), donantes.size() - nuevos.size());
    }

    private void avisarNotificaciones(Donante donante) {
        notificacionClient.NuevoDestinatario(
                donante.getUsuario(),
                List.of(new ContactoDTO(TipoContacto.EMAIL, donante.getMail()))
        );
        notificacionClient.NotificarCredencialesTemporales(donante);
    }

    private void avisarIncentivos(Donante donante) {
        try {
            incentivoClient.NotificarNuevoDonante(donante);
        } catch (Exception e) {
            log.warn("No se pudo avisar a incentivos el alta de {}: {}", donante.getMail(), e.getMessage());
        }
    }
}

package ar.edu.utn.frba.ddsi.incentivos.services.impl;

import ar.edu.utn.frba.ddsi.incentivos.services.MisionService;
import ar.edu.utn.frba.ddsi.incentivos.dto.DonanteCreateRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.DonanteResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.EventoDonacionRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.Pagina;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.SubDonacion;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mapper.DonanteMapper;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.ProgresoCategoria;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.ProgresoMision;
import ar.edu.utn.frba.ddsi.incentivos.models.repositories.DonantesRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.DonanteService;
import ar.edu.utn.frba.ddsi.incentivos.services.clients.N8nClient;
import ar.edu.utn.frba.ddsi.incentivos.services.clients.NotificacionClient;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicLong;

@AllArgsConstructor
@Service
public class DonanteServiceImpl implements DonanteService {

    private final DonantesRepository donantesRepository;
    private final NotificacionClient notificacionClient;
    private final N8nClient n8nClient;
    private final MisionService misionService;


    @Override
    public DonanteResponse crearDonante(DonanteCreateRequest req) {
        Donante d = new Donante(req.nombre(), req.apellido(), req.usuarioId());
        d.setId(req.id());
        // arranca con todas las misiones de las tres categorias, la primera es la actual
        misionService.asignarMisiones(d);
        donantesRepository.save(d);
        return DonanteMapper.toResponse(d);
    }

    @Override
    public Page<DonanteResponse> listarDonantes(Pageable pageable) {
        return donantesRepository.findAll(pageable)
                .map(DonanteMapper::toResponse);
    }

    // transaccional: el progreso de la mision y los avisos de mision o categoria ganada (outbox)
    // se guardan juntos. tambien lo llama el listener de rabbit, que no tiene sesion abierta
    @Override
    @Transactional
    public void registrarEventoDonacion(Long donanteId, EventoDonacionRequest evento) {
        Donante d = getOr404(donanteId);

        // si la subdonacion ya llego antes (ej: cuando se asigno) conservamos lo que este evento no trae
        SubDonacion previa = d.getDonaciones().stream()
                .filter(s -> s.getId() != null && s.getId().equals(evento.subdonacionId()))
                .findFirst()
                .orElse(null);

        // armamos la subdonacion local
        SubDonacion sub = new SubDonacion();
        sub.setId(evento.subdonacionId());
        sub.setDonante(d);
        sub.setFecha(evento.fecha() != null ? evento.fecha() : LocalDateTime.now());
        sub.setCantidad(evento.cantidad());
        sub.setCategoria(evento.categoria() != null || previa == null
                ? evento.categoria() : previa.getCategoria());
        sub.setSubCategoria(evento.subCategoria() != null || previa == null
                ? evento.subCategoria() : previa.getSubCategoria());
        sub.setEstado(evento.estado());
        sub.setBeneficiarioAsignadoId(evento.beneficiarioAsignadoId() != null || previa == null
                ? evento.beneficiarioAsignadoId() : previa.getBeneficiarioAsignadoId());

        // si ya existia la actualizamos
        d.getDonaciones().removeIf(s -> s.getId() != null && s.getId().equals(sub.getId()));
        d.getDonaciones().add(sub);
        d.setUltimaInteraccion(LocalDateTime.now());

        // avance de mision actual
        ProgresoCategoria cat = d.getCategoriaActual();
        if (cat != null && cat.getMisionActual() != null) {
            ProgresoMision m = cat.getMisionActual();
            m.registrarDonacion(sub);
            if (m.estaCompletada()) {
                premiarMisionCompletada(d, m);
                if (!cat.avanzar()) {
                    subirDeCategoria(d);
                }
            }
        }

        donantesRepository.save(d);
    }

    private void premiarMisionCompletada(Donante d, ProgresoMision m){
        Insignia insignia = new Insignia();
        insignia.setDonante(d);
        insignia.setNombre(m.getDefinicion().getNombre());
        insignia.setDescripcionMision(m.getDefinicion().getDescripcion());
        if (m.getDefinicion().getCategoria() != null)
            insignia.setCategoria(m.getDefinicion().getCategoria().getNombre());
        insignia.setFechaObtenida(LocalDateTime.now());
        // arranca oculta: se ve en el perfil solo si el donante la configura como visible
        insignia.setVisible(false);

        d.getInsignias().add(insignia);

        // notificacion al donante
        notificacionClient.enviar(d.getDestinatarioId(),
                "¡Completaste una misión!",
                "¡Felicitaciones! Completaste la misión \"" + m.getDefinicion().getNombre()
                        + "\" y ganaste la insignia \"" + insignia.getNombre() + "\".");


        // difusion del logro a redes via n8n
        n8nClient.difundirInsignia(d.getId(), d.getNombre(), insignia.getNombre(), insignia.getDescripcionMision(),d.getNombreCategoria());
    }

    private void subirDeCategoria(Donante d){
        // se compara contra las categorias, no contra las misiones: en la ultima categoria no hay a donde subir
        if (d.getCategoriaActualIdx() + 1 < d.getCategorias().size()) {
            d.setCategoriaActualIdx(d.getCategoriaActualIdx() + 1);
            notificacionClient.enviar(d.getDestinatarioId(),
                    "¡Subiste de categoría!",
                    "¡Subiste de categoría! Ahora sos " + d.getNombreCategoria()
                            + ". Seguí donando para desbloquear las nuevas misiones.");
        }
    }

    private Donante getOr404(Long id) {
        return donantesRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Donante no encontrado: " + id));
    }

}

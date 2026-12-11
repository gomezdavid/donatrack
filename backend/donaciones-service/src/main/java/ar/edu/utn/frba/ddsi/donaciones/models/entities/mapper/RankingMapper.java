package ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.asignacion.CoincidenciaResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.asignacion.PuntajeResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.asignacion.RankingResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Coincidencia;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Puntaje;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Ranking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import org.springframework.data.domain.Page;

import java.util.List;

public class RankingMapper {
    public static RankingResponse toResponse(
            Ranking ranking
    ) {
        List<Coincidencia> coincidencias = ranking.getCoincidencias() != null
                ? ranking.getCoincidencias()
                : List.of();
        Pagina<Coincidencia> pagina = new Pagina<>(
                coincidencias,
                0,
                coincidencias.size(),
                coincidencias.isEmpty() ? 0 : 1
        );
        return toResponse(ranking, pagina);
    }

    public static RankingResponse toResponse(
            Ranking ranking,
            Pagina<Coincidencia> coincidencias
    ) {
        SubDonacion subDonacion = ranking.getSubDonacion();
        SubCategoria subCategoria = subDonacion != null ? subDonacion.getSubCategoria() : null;

        return new RankingResponse(
                ranking.getId(),
                subDonacion != null ? subDonacion.getId() : null,
                subCategoria != null ? subCategoria.getDescripcion() : null,
                (subCategoria != null && subCategoria.getUnidadMinima() != null) ? subCategoria.getUnidadMinima().name() : null,
                subDonacion != null ? subDonacion.getCantidad() : null,
                subDonacion != null ? DonacionMapper.donanteNombre(subDonacion) : null,
                ranking.getFechaAlta().toLocalDate(),
                ranking.getTop10().stream().map(puntaje -> toResponse(puntaje, subDonacion)).toList(),
                coincidencias != null
                        ? PaginaMapper.toResponse(coincidencias, RankingMapper::toResponse)
                        : null
        );
    }

    private static CoincidenciaResponse toResponse(Coincidencia coincidencia) {
        SubDonacion subDonacion = coincidencia.getSubDonacion();
        return new CoincidenciaResponse(
                coincidencia.getAlgoritmo(),
                coincidencia.getPuntajes().stream().map(puntaje -> toResponse(puntaje, subDonacion)).toList()
        );
    }

    public static PuntajeResponse toResponse(Puntaje puntaje, SubDonacion subDonacion) {
        Necesidad necesidad = puntaje.getNecesidad();
        Long pedidoId = (necesidad != null && subDonacion != null)
                ? necesidad.getPedido(subDonacion).map(pedido -> pedido.getId()).orElse(null)
                : null;
        Beneficiario beneficiario = necesidad != null ? necesidad.getBeneficiario() : null;

        return new PuntajeResponse(
                necesidad != null ? necesidad.getId() : null,
                pedidoId,
                necesidad != null ? necesidad.getDescripcion() : null,
                beneficiario != null ? beneficiario.getRazonSocial() : null,
                puntaje.getPuntaje()
        );
    }
}

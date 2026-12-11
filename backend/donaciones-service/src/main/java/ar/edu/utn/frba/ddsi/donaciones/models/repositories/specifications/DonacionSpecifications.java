package ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications;

import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.DonacionFiltro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Donacion;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

public class DonacionSpecifications {
    // TODO: revisar

    private DonacionSpecifications() {
    }

    public static Specification<Donacion> from(DonacionFiltro filtro) {
        return Specification
                .where(byDonanteId(filtro.donanteId()))
                .and(byRepresentanteId(filtro.representanteId()))
                .and(byFechaInicio(filtro.fechaInicio()))
                .and(byFechaFin(filtro.fechaFin()))
                .and((root, query, cb) -> cb.isTrue(root.get("activo")));
    }

    public static Specification<Donacion> byDonanteId(Integer donanteId) {
        return (root, query, cb) -> donanteId == null ? null : cb.equal(root.get("donante").get("id"), donanteId);
    }

    public static Specification<Donacion> byRepresentanteId(Integer representanteId) {
        return (root, query, cb) -> representanteId == null ? null : cb.equal(root.get("representante").get("id"), representanteId);
    }

    public static Specification<Donacion> byFechaInicio(LocalDate fechaInicio) {
        return (root, query, cb) -> fechaInicio == null ? null : cb.greaterThanOrEqualTo(root.get("fecha"), fechaInicio);
    }

    public static Specification<Donacion> byFechaFin(LocalDate fechaFin) {
        return (root, query, cb) -> fechaFin == null ? null : cb.lessThanOrEqualTo(root.get("fecha"), fechaFin);
    }
}

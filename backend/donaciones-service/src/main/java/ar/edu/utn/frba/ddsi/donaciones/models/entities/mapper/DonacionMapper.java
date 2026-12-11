package ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper;


import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.clients.SubDonacionRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.*;
import ar.edu.utn.frba.ddsi.donaciones.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Direccion;
import org.springframework.data.domain.Page;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class DonacionMapper {

    public static DonacionResponse toResponse(Donacion donacion) {
        return new DonacionResponse(
                donacion.getId(),
                donacion.getDonante().getId(),
                donacion.getRepresentante() != null ?
                        donacion.getRepresentante().getId() :
                        null,
                donacion.getDescripcion(),
                null
        );
    }

    public static DonacionResponse toResponse(Donacion donacion, Page<SubDonacion> subdonaciones) {
        return new DonacionResponse(
                donacion.getId(),
                donacion.getDonante().getId(),
                donacion.getRepresentante() != null ?
                        donacion.getRepresentante().getId() :
                        null,
                donacion.getDescripcion(),
                PaginaMapper.toResponse(subdonaciones, DonacionMapper::toResponse)
        );
    }

    public static SubDonacionResponse toResponse(SubDonacion subDonacion) {
        return toResponse(subDonacion, null);
    }

    public static SubDonacionResponse toResponse(SubDonacion subDonacion, Map<Long, LocalDate> vencimientos) {
        Pagina<BienResponse> bienesPagina = (subDonacion.getBienes() != null && org.hibernate.Hibernate.isInitialized(subDonacion.getBienes())) ?
                PaginaMapper.toResponse(new org.springframework.data.domain.PageImpl<>(subDonacion.getBienes()), DonacionMapper::toResponse) : null;
        Pagina<EstadoSubDonacionResponse> historialPagina = (subDonacion.getHistorial() != null && org.hibernate.Hibernate.isInitialized(subDonacion.getHistorial())) ?
                PaginaMapper.toResponse(new org.springframework.data.domain.PageImpl<>(subDonacion.getHistorial()), DonacionMapper::toResponse) : null;

        return new SubDonacionResponse(
                subDonacion.getId(),
                subDonacion.getDonacion().getId(),
                subDonacion.getPedido() != null ? subDonacion.getPedido().getNecesidad().getId() : null,
                CategoriaMapper.toResponse(subDonacion.getSubCategoria()),
                subDonacion.getEstado(),
                subDonacion.getFechaAlta().toLocalDate(),
                subDonacion.getCantidad(),
                subDonacion.getPesoKg(),
                subDonacion.getVolumenM3(),
                bienesPagina,
                historialPagina,
                donanteId(subDonacion),
                donanteNombre(subDonacion),
                vencimientos != null ? vencimientos.get(subDonacion.getId()) : null,
                beneficiarioId(subDonacion),
                beneficiarioNombre(subDonacion)
        );
    }

    public static SubDonacionResponse toResponse(
            SubDonacion subDonacion,
            Page<Bien> bienes,
            Page<HistorialEstadoDonacion> estadoDonaciones
    ) {
        return toResponse(subDonacion, bienes, estadoDonaciones, null);
    }

    public static SubDonacionResponse toResponse(
            SubDonacion subDonacion,
            Page<Bien> bienes,
            Page<HistorialEstadoDonacion> estadoDonaciones,
            Map<Long, LocalDate> vencimientos
    ) {
        return new SubDonacionResponse(
                subDonacion.getId(),
                subDonacion.getDonacion().getId(),
                subDonacion.getPedido() != null ? subDonacion.getPedido().getNecesidad().getId() : null,
                CategoriaMapper.toResponse(subDonacion.getSubCategoria()),
                subDonacion.getEstado(),
                subDonacion.getFechaAlta().toLocalDate(),
                subDonacion.getCantidad(),
                subDonacion.getPesoKg(),
                subDonacion.getVolumenM3(),
                PaginaMapper.toResponse(bienes, DonacionMapper::toResponse),
                PaginaMapper.toResponse(estadoDonaciones, DonacionMapper::toResponse),
                donanteId(subDonacion),
                donanteNombre(subDonacion),
                vencimientos != null ? vencimientos.get(subDonacion.getId()) : null,
                beneficiarioId(subDonacion),
                beneficiarioNombre(subDonacion)
        );
    }

    private static Long donanteId(SubDonacion subDonacion) {
        Donante donante = subDonacion.getDonacion() != null ? subDonacion.getDonacion().getDonante() : null;
        return donante != null ? donante.getId() : null;
    }

    private static Long beneficiarioId(SubDonacion subDonacion) {
        if (subDonacion.getPedido() == null || subDonacion.getPedido().getNecesidad() == null)
            return null;
        var beneficiario = subDonacion.getPedido().getNecesidad().getBeneficiario();
        return beneficiario != null ? beneficiario.getId() : null;
    }

    private static String beneficiarioNombre(SubDonacion subDonacion) {
        if (subDonacion.getPedido() == null || subDonacion.getPedido().getNecesidad() == null)
            return null;
        var beneficiario = subDonacion.getPedido().getNecesidad().getBeneficiario();
        if (beneficiario == null) return null;
        if (beneficiario.getRazonSocial() != null && !beneficiario.getRazonSocial().isBlank())
            return beneficiario.getRazonSocial();
        return null;
    }

    public static String donanteNombre(SubDonacion subDonacion) {
        Donante donante = subDonacion.getDonacion() != null ? subDonacion.getDonacion().getDonante() : null;
        if (donante == null) return null;
        if (donante.getTipoDonante() == TipoDonante.JURIDICO) return donante.getRazonSocial();
        String nombre = donante.getNombre() != null ? donante.getNombre() : "";
        String apellido = donante.getApellido() != null ? donante.getApellido() : "";
        String resultado = (nombre + " " + apellido).trim();
        return resultado.isEmpty() ? null : resultado;
    }

    public static BienResponse toResponse(Bien bien) {
        return new BienResponse(
                bien.getId(),
                bien.getDescripcion(),
                bien.getMediaId(),
                bien.getCantidad(),
                bien.getPesoKg(),
                bien.getVolumenM3(),
                bien.getEstado(),
                bien.getVencimiento()
        );
    }

    public static EstadoSubDonacionResponse toResponse(HistorialEstadoDonacion estadoDonacion) {
        return new EstadoSubDonacionResponse(
                estadoDonacion.getId(),
                estadoDonacion.getResponsable(),
                estadoDonacion.getEstado(),
                estadoDonacion.getRazon(),
                estadoDonacion.getMediaId()
        );
    }

    public static Bien toEntity(BienRequestCreate request) {
        return Bien
                .builder()
                .descripcion(request.descripcion())
                .mediaId(request.mediaId())
                .cantidad(request.cantidad())
                .pesoKg(request.pesoKG())
                .volumenM3(request.volumenM3())
                .vencimiento(request.vencimiento())
                .estado(request.estadoUso())
                .build();
    }

    public static EntregaResponse toEntregaResponse(SubDonacion subDonacion) {
        Beneficiario beneficiario = subDonacion.getPedido().getNecesidad().getBeneficiario();
        Direccion direccion = beneficiario.getDireccion();
        return new EntregaResponse(
                subDonacion.getId(),
                subDonacion.getDonacion().getDonante().getId(),
                beneficiario.getId(),
                direccion.getDireccion(),
                direccion.getLatitud(),
                direccion.getLongitud(),
                subDonacion.getPesoKg(),
                subDonacion.getVolumenM3(),
                subDonacion.getCantidad()
        );
    }

    public static SubDonacionRequest toSubDonacionRequest(SubDonacion subDonacion) {
        return new SubDonacionRequest(
                subDonacion.getId(),
                LocalDateTime.now(),
                subDonacion.getCantidad(),
                subDonacion.getSubCategoria().getCategoria().getDescripcion(),
                subDonacion.getSubCategoria().getDescripcion(),
                subDonacion.getEstado(),
                subDonacion.getPedido().getNecesidad().getBeneficiario().getId()
        );
    }
}

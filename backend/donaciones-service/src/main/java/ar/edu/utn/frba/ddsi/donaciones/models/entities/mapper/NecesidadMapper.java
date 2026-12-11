package ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper;

import ar.edu.utn.frba.ddsi.donaciones.dto.necesidad.NecesidadResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidad.PedidoRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidad.PedidoResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import org.springframework.data.domain.Page;

public class NecesidadMapper {

    public static NecesidadResponse toResponse(Necesidad necesidad) {
        return new NecesidadResponse(
                necesidad.getId(),
                BeneficiarioMapper.toResponse(necesidad.getBeneficiario()),
                necesidad.getDescripcion(),
                necesidad.getEstado(),
                necesidad.getFechaInicio(),
                necesidad.getFechaFinalizacion(),
                null
        );
    }

    public static NecesidadResponse toResponse(Necesidad necesidad, Page<Pedido> pedidos) {
        return new NecesidadResponse(
                necesidad.getId(),
                BeneficiarioMapper.toResponse(necesidad.getBeneficiario()),
                necesidad.getDescripcion(),
                necesidad.getEstado(),
                necesidad.getFechaInicio(),
                necesidad.getFechaFinalizacion(),
                PaginaMapper.toResponse(pedidos, NecesidadMapper::toResponse)
        );
    }

    public static PedidoResponse toResponse(Pedido pedido) {
        return new PedidoResponse(
                pedido.getId(),
                CategoriaMapper.toResponse(pedido.getSubCategoria()),
                pedido.getCantidadActual(),
                pedido.getCantidadObjetivo(),
                null
        );
    }

    public static PedidoResponse toResponse(Pedido pedido, Page<SubDonacion> subDonacions) {
        return new PedidoResponse(
                pedido.getId(),
                CategoriaMapper.toResponse(pedido.getSubCategoria()),
                pedido.getCantidadActual(),
                pedido.getCantidadObjetivo(),
                PaginaMapper.toResponse(subDonacions, SubDonacion::getId)
        );
    }
}

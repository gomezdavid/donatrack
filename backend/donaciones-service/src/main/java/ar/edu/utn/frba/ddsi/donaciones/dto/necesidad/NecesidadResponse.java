package ar.edu.utn.frba.ddsi.donaciones.dto.necesidad;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.EstadoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;

import java.time.LocalDate;
import java.util.List;

public record NecesidadResponse(
        Long   id,
        BeneficiarioResponse beneficiario,
        String descripcion,

        EstadoNecesidad estado,

        LocalDate fechaInicio,
        LocalDate fechaFinalizacion,

        Pagina<PedidoResponse> pedidos
)
{}

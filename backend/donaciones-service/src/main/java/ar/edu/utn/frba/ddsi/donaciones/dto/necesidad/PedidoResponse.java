package ar.edu.utn.frba.ddsi.donaciones.dto.necesidad;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.categoria.SubCategoriaResponse;

public record PedidoResponse(
        Long   id,
        SubCategoriaResponse subCategoria,
        Double actual,
        Double objetivo,
        Pagina<Long> subDonacionesId
) {}

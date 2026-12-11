package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.necesidad;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;

public record PedidoResponse(
        Long   id,
        SubCategoriaResponse subCategoria,
        Double actual,
        Double objetivo,
        Pagina<Long> subDonacionesId
) {}

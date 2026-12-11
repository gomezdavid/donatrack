package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;


import java.time.LocalDate;

public record SubDonacionResponse(
        Long id,
        Long donacionId,
		Long necesidadId,
        SubCategoriaResponse subCategoria,

        String estado,
		LocalDate fechaDonacion,

        Double cantidad,
        Double pesoKG,
        Double volumenM3,

        Pagina<BienResponse> bienes,
        Pagina<EstadoSubDonacionResponse> estados,

        Long donanteId,
        String donanteNombre,
        LocalDate vencimiento,
        Long beneficiarioId,
        String beneficiarioNombre,
        String imagenUrl
) {}
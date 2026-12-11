package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;

import java.time.LocalDate;
import java.util.List;

public record SubDonacionResponse(
        Long id,
        Long donacionId,
		Long necesidadId,
        SubCategoriaResponse subCategoria,

        EstadoDonacion estado,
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
        String beneficiarioNombre
) {}
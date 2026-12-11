package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario.BeneficiarioRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario.BeneficiarioRequestUpdate;
import ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.BeneficiarioFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidad.NecesidadResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Rubro;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface BeneficiarioService {
    Pagina<BeneficiarioResponse> findAll(BeneficiarioFiltro filtro, Pageable pageable);

    BeneficiarioResponse findById(Long id);

    Pagina<NecesidadResponse> findNecesidadesByBeneficiarioId(Long id, Pageable pageable);

    BeneficiarioResponse create(BeneficiarioRequestCreate request);

    BeneficiarioResponse update(Long id, BeneficiarioRequestUpdate request);

	List<TipoEntidad> findAllTiposEntidad();
}

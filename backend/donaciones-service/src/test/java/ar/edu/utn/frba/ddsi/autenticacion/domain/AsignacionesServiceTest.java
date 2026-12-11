package ar.edu.utn.frba.ddsi.autenticacion.domain;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.ParametrosMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Ranking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.TipoAlgoritmo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.AlgoritmoAsignacionInterface;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Atributo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.BeneficiariosRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.asignacion.CoincidenciasRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.asignacion.RankingRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.SubDonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.necesidad.NecesidadesRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.ParametrosMatchmakingService;
import ar.edu.utn.frba.ddsi.donaciones.services.impl.AsignacionesServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AsignacionesServiceTest {

    @Mock
    private RankingRepository rankingRepository;
    @Mock
    private CoincidenciasRepository coincidenciasRepository;
    @Mock
    private NecesidadesRepository necesidadesRepository;
    @Mock
    private BeneficiariosRepository beneficiariosRepository;
    @Mock
    private SubDonacionesRepository subDonacionesRepository;
    @Mock
    private ParametrosMatchmakingService parametrosService;

    @Test
    void alCorrerMatchmakingEspecificoDesactivaLosRankingsPrevios() {
        AlgoritmoAsignacionInterface algoritmo = org.mockito.Mockito.mock(AlgoritmoAsignacionInterface.class);
        when(algoritmo.getTipoAlgoritmo()).thenReturn(TipoAlgoritmo.PRIORIDAD_SUBATENDIDOS);
        when(algoritmo.filtrarNecesidades(any(), any(), any())).thenReturn(List.of());
        when(parametrosService.vigentes()).thenReturn(ParametrosMatchmaking.porDefecto());

        SubDonacion subDonacion = subDonacion(1L);
        when(subDonacionesRepository.findByIdAndActivoTrue(1L)).thenReturn(Optional.of(subDonacion));
        when(necesidadesRepository.findEnProcesoPorSubCategoriaAndEstado(any(), any(), any()))
                .thenReturn(Page.empty());

        AsignacionesServiceImpl service = new AsignacionesServiceImpl(
                List.of(algoritmo),
                rankingRepository,
                coincidenciasRepository,
                necesidadesRepository,
                beneficiariosRepository,
                subDonacionesRepository,
                parametrosService);

        service.realizarMatchmakingEspecifico(1L, PageRequest.of(0, 10));

        verify(rankingRepository).desactivarPorSubDonacionIds(Set.of(1L));
        verify(rankingRepository).save(any(Ranking.class));
    }

    private SubDonacion subDonacion(Long id) {
        Categoria categoria = Categoria.builder().descripcion("Alimentos").atributo(Atributo.VENCIMIENTO).build();
        categoria.setId(1L);
        SubCategoria subCategoria = SubCategoria.builder()
                .descripcion("Fideos secos").categoria(categoria).unidadMinima(Unidad.KG).build();
        subCategoria.setId(1L);
        SubDonacion subDonacion = SubDonacion.builder()
                .subCategoria(subCategoria).cantidad(10.0).estado(EstadoDonacion.Deposito).build();
        subDonacion.setId(id);
        return subDonacion;
    }
}

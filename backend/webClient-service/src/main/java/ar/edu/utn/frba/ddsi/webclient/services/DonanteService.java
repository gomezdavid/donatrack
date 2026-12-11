package ar.edu.utn.frba.ddsi.webclient.services;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.donante.*;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PagNomQuery;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.CategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.BienResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.UbicacionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos.InsigniasResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos.MetricasDonanteResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos.MisionesDonanteResponse;
import ar.edu.utn.frba.ddsi.webclient.mappers.DonanteMapper;
import ar.edu.utn.frba.ddsi.webclient.mappers.PaginaMapper;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ServerApiCaller;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Datos e integraciones de las secciones del panel del donante. */
@Service
@RequiredArgsConstructor
public class DonanteService {

    private final ClientApiCaller clientApiCaller;
    private final ServerApiCaller serverApiCaller;

    @Value("${incentivos.service.url}")
    private String incentivosUrl;

    @Value("${donaciones.service.url}")
    private String donacionesUrl;

    @Value("${logistica.service.url}")
    private String logisticaUrl;

    private static final List<String> ESTADOS = List.of(
            "Deposito", "Asignado", "ListoEntrega", "EnTraslado", "Entregado", "EntregaFallida", "Vencido"
    );

    public Pagina<SubDonacionResponse> getDonacionesActivas(Long donanteId) {
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/donaciones/subdonaciones")
                .queryParam("donanteId", donanteId)
                .queryParam("estado", "EnTraslado")
                .queryParam("size", 50)
                .build().toUri();
        return clientApiCaller.get(uri, new ParameterizedTypeReference<Pagina<SubDonacionResponse>>() {});
    }

    public Pagina<EntregaResponse> getEntregasActivas(List<Long> subDonacionIds) {
        if (subDonacionIds == null || subDonacionIds.isEmpty())
            return new Pagina<>(List.of(), 0, 50, 0);

        URI uri = UriComponentsBuilder.fromUriString(logisticaUrl)
                .path("/entregas")
                .queryParam("ids", subDonacionIds)
                .queryParam("estado", "EN_TRASLADO")
                .queryParam("size", 50)
                .build().toUri();

        return clientApiCaller.get(uri, new ParameterizedTypeReference<Pagina<EntregaResponse>>() {});
    }

    public Pagina<UbicacionResponse> getUbicacionesActivas(List<Long> camionIds) {
        if (camionIds == null || camionIds.isEmpty())
            return new Pagina<>(List.of(), 0, 50, 0);

        URI uri = UriComponentsBuilder.fromUriString(logisticaUrl)
                .path("/logistica-service/ubicacion")
                .queryParam("camionIds", camionIds)
                .queryParam("size", 50)
                .build().toUri();

        return clientApiCaller.get(uri, new ParameterizedTypeReference<Pagina<UbicacionResponse>>() {});
    }

    public List<FiltroOpcionDTO> findFiltroEstados() {
        List<String> estados = ESTADOS;

        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl).path("/donaciones/estados").build().toUri();
        List<String> desdeApi = clientApiCaller.get(uri, new ParameterizedTypeReference<List<String>>() {});
        if (desdeApi != null && !desdeApi.isEmpty()) estados = desdeApi;

        List<FiltroOpcionDTO> opciones = new ArrayList<>();
        opciones.add(new FiltroOpcionDTO("todos", "Todos"));
        estados.forEach(e -> opciones.add(new FiltroOpcionDTO(e, DonanteMapper.ETIQUETA_TO_ESTADO.getOrDefault(e, e))));
        return opciones;
    }

    public List<FiltroOpcionDTO> findFiltroCategorias() {
        return DonanteMapper.toFiltroOpcion(findCategoriasCatalogo());
    }

    public List<FiltroOpcionDTO> findFiltroSubcategorias(Long categoriaId) {
        if (categoriaId == null) return List.of();
        return findSubcategoriasCatalogo().stream()
                .filter(sc -> categoriaId.equals(sc.categoriaId()))
                .map(sc -> new FiltroOpcionDTO(String.valueOf(sc.id()), sc.descripcion()))
                .toList();
    }

    public Pagina<EntidadRegistradaDTO> findEntidadesRegistradas(PagNomQuery query) {
        int page = Math.max(1, query.pagina());
        String nombre = query.nombre() == null ? "" : query.nombre().trim();

        var uriBuilder = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/beneficiarios")
                .queryParam("page", page - 1)
                .queryParam("size", 9)
                .queryParam("sort", "razonSocial,asc");

        if (!nombre.isBlank()) uriBuilder.queryParam("nombre", nombre);

        URI requestUri = uriBuilder.build().encode().toUri();
        Pagina<BeneficiarioResponse> response = clientApiCaller.get(requestUri,
                new ParameterizedTypeReference<Pagina<BeneficiarioResponse>>() {});

        if (response == null || response.elementos() == null)
            throw new IllegalStateException("La respuesta de entidades está vacía.");

        return PaginaMapper.toResponse(response, DonanteMapper::toEntidadRegistradaDTO);
    }

    public MisionesDonanteResponse findMisiones(Long donanteId) {
        URI uri = UriComponentsBuilder.fromUriString(incentivosUrl)
                .path("/incentivos-service/incentivos/{id}/misiones")
                .buildAndExpand(donanteId)
                .toUri();
        return serverApiCaller.get(uri, MisionesDonanteResponse.class);
    }

    // null si incentivos no responde, el perfil se muestra igual sin el panel de impacto
    public MetricasDonanteResponse findMetricas(Long donanteId) {
        URI uri = UriComponentsBuilder.fromUriString(incentivosUrl)
                .path("/incentivos-service/incentivos/{id}/metricas")
                .buildAndExpand(donanteId)
                .toUri();
        return serverApiCaller.get(uri, MetricasDonanteResponse.class);
    }

    public List<InsigniaDTO> findInsignias(Long donanteId) {
        URI uri = UriComponentsBuilder.fromUriString(incentivosUrl)
                .path("/incentivos-service/incentivos/{id}/insignias")
                .buildAndExpand(donanteId)
                .toUri();

        List<InsigniasResponse> insignias = clientApiCaller.get(
                uri, new ParameterizedTypeReference<List<InsigniasResponse>>() {
                });

        if (insignias == null) throw new IllegalStateException("La respuesta de insignias está vacía.");

        return insignias.stream()
                .map(i -> new InsigniaDTO(i.id(), i.nombre(), "unlocked", i.descripcion(), i.categoria(), i.visible()))
                .toList();
    }

    public Pagina<DonacionRealizadaDTO> findMisDonaciones(
            Long donanteId, String estado, Long categoriaId, Long subCategoriaId,
            int page, int size
    ) {
        UriComponentsBuilder ub = UriComponentsBuilder
                .fromUriString(donacionesUrl)
                .path("/donaciones/subdonaciones")
                .queryParam("donanteId", donanteId)
                .queryParam("page", page)
                .queryParam("size", size);

        if (estado != null && DonanteMapper.ETIQUETA_TO_ESTADO.containsKey(estado))
            ub.queryParam("estado", estado);
        if (categoriaId    != null) ub.queryParam("categoriaId", categoriaId);
        if (subCategoriaId != null) ub.queryParam("subCategoriaId", subCategoriaId);

        Pagina<SubDonacionResponse> resp = clientApiCaller.get(
                ub.build().toUri(),
                new ParameterizedTypeReference<Pagina<SubDonacionResponse>>() {}
        );

        if (resp == null || resp.elementos() == null)
            throw new IllegalStateException("La respuesta de donaciones está vacía.");

        List<CategoriaResponse> categoriasCatalogo = findCategoriasCatalogo();
        List<DonacionRealizadaDTO> elementos = resp.elementos().stream()
                .map(subDonacion ->
                        DonanteMapper.toDonacionRealizadaDTO(subDonacion, categoriasCatalogo, findFirstMediaId(subDonacion.id()))
                )
                .toList();

        return new Pagina<>(elementos, resp.numeroPag(), resp.tamanoPag(), resp.totalPag());
    }

    private String findFirstMediaId(Long subDonacionId) {
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/donaciones/subdonaciones/{id}")
                .queryParam("bienes_size", 1)
                .buildAndExpand(subDonacionId)
                .toUri();
        SubDonacionResponse detalle = clientApiCaller.get(uri, SubDonacionResponse.class);
        if (detalle == null || detalle.bienes() == null || detalle.bienes().elementos() == null)
            throw new IllegalStateException("El detalle de la donación está vacío.");
        return detalle.bienes().elementos().stream()
                .map(BienResponse::mediaId)
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    public ResponseEntity<byte[]> getImagenSubdonacion(Long id){
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/imagenes/subdonaciones/{id}")
                .buildAndExpand(id)
                .toUri();
        return clientApiCaller.getBytes(uri);
    }

    public ResponseEntity<byte[]> getImagen(String imagenId) {
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/imagenes/{id}")
                .buildAndExpand(imagenId)
                .toUri();
        return clientApiCaller.getBytes(uri);
    }

    private List<CategoriaResponse> findCategoriasCatalogo() {
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/categorias")
                .queryParam("size", 500)
                .build().toUri();
        Pagina<CategoriaResponse> page = clientApiCaller.get(uri,
                new ParameterizedTypeReference<Pagina<CategoriaResponse>>() {});
        if (page == null || page.elementos() == null) throw new IllegalStateException("El catálogo de categorías está vacío.");
        return page.elementos();
    }

    private List<SubCategoriaResponse> findSubcategoriasCatalogo() {
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/subcategorias")
                .queryParam("size", 500)
                .build().toUri();
        Pagina<SubCategoriaResponse> page = clientApiCaller.get(uri,
                new ParameterizedTypeReference<Pagina<SubCategoriaResponse>>() {});
        if (page == null || page.elementos() == null) throw new IllegalStateException("El catálogo de subcategorías está vacío.");
        return page.elementos();
    }

    // Reutiliza implementación similar a AdminService
    public List<Integer> pageWindow(int current, int total) {
        List<Integer> w = new ArrayList<>();
        if (total <= 7) {
            for (int i = 0; i < total; i++) w.add(i);
            return w;
        }
        w.add(0);
        if (current > 2) w.add(null);
        for (int i = Math.max(1, current - 1); i <= Math.min(total - 2, current + 1); i++) w.add(i);
        if (current < total - 3) w.add(null);
        w.add(total - 1);
        return w;
    }
}

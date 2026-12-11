package ar.edu.utn.frba.ddsi.webclient.services;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.AlgoritmoOpcionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.AsignacionAlternativaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.AsignacionViewDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.CamionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.MesOpcionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.RankingDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.RankingPorAlgoritmoDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.ResultadoImportacionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.asignacion.CoincidenciaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.asignacion.PuntajeResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.asignacion.RankingResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.admin.CrearDonanteDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.DonacionRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.BienRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.CategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.admin.CategoriaDTOAdmin;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.admin.CrearDonacionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.admin.BienFormDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.EstadoSubDonacionRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.importador.ImportacionConfirmResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.importador.ImportacionFilaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.necesidad.AsignacionPedidoRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos.PaginaRanking;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos.RankingIncentivosResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.CamionCreateRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.CamionUpdateRequest;
import ar.edu.utn.frba.ddsi.webclient.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import ar.edu.utn.frba.ddsi.webclient.mappers.AdminMapper;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ServerApiCaller;
import lombok.RequiredArgsConstructor;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AdminService {
    private final ClientApiCaller clientApiCaller;
    private final ServerApiCaller serverApiCaller;

    @Value("${donaciones.service.url}")
    private String donacionesUrl;

    @Value("${logistica.service.url}")
    private String logisticaUrl;

    @Value("${incentivos.service.url}")
    private String incentivosUrl;

    public static final LocalDate FECHA_NACIMIENTO_MINIMA = LocalDate.of(1900, 1, 1);

    public static final int EDAD_MINIMA = 18;

    private static final int TAMANO_LOTE_IMPORTACION = 500;

    private static final String ESTADO_INVALIDO = "INVALIDO";

    private static final List<String> SECCIONES = List.of(
            "registrar", "depositos", "asignar", "camiones", "metricas", "importar"
    );

    private static final Map<String, String> TITULOS = Map.of(
            "registrar", "Panel de Administrador",
            "depositos", "Donaciones",
            "asignar", "Asignar Donacion",
            "camiones", "Administrar camiones",
            "metricas", "Metricas",
            "importar", "Importar CSV"
    );

    public Map<String, Object> cargarPanel(
            String seccion, String tipo, int page, int size, String q, String algoritmo, String mes
    ) {
        Map<String, Object> model = new LinkedHashMap<>();

        String activa = seccion != null && SECCIONES.contains(seccion) ? seccion : "registrar";
        String tipoDonante = "JURIDICO".equalsIgnoreCase(tipo) ? "JURIDICO" : "HUMANO";

        // Algoritmos
        Pagina<Object> vacia = new Pagina<>(List.of(), page, size, 0);
        try {
            List<String> algoritmosDisponibles = "asignar".equals(activa) ? getAlgoritmos() : List.of();
            String algoritmoSeleccionado = normalizarAlgoritmo(algoritmo, algoritmosDisponibles);

            Pagina<AsignacionViewDTO> asignacionesPage = "asignar".equals(activa)
                    ? findAsignacionesPaginadas(page, size, algoritmoSeleccionado)
                    : new Pagina<>(List.of(), page, size, 0);

            model.put("asignacionesPage", asignacionesPage);
            model.put("asignacionesWindow", pageWindow(page, asignacionesPage.totalPag()));
            model.put("algoritmos", algoritmosDisponibles.stream().map(AdminMapper::toAlgoritmoOpcion).toList());
            model.put("algoritmoSeleccionado", algoritmoSeleccionado);
        } catch (Exception e) {
            model.put("asignacionesPage", vacia);
            model.put("asignacionesWindow", pageWindow(page, 0));
            model.put("algoritmos", List.of());
            model.put("algoritmoSeleccionado", AdminMapper.ALGORITMO_TODOS);
            model.put("errorMessage", "Ocurrio un error, puede ser que donaciones service esté caido");
        }

        try {
            Pagina<DonanteResponse>      donantesPage = findDonantesPaginados(page, size, q);
            Pagina<SubDonacionResponse> depositosPage = findDepositosPaginados(page, size);

            model.put("donantesPage", donantesPage);
            model.put("depositosPage", depositosPage);
            model.put("currentQ", q == null ? "" : q);
            model.put("pageWindow",      pageWindow(donantesPage.numeroPag(),  donantesPage.totalPag()));
            model.put("depositosWindow", pageWindow(depositosPage.numeroPag(), depositosPage.totalPag()));
            model.put("currentSize", donantesPage.tamanoPag());
            model.put("tipoOrganizaciones", getTiposOrganizacion());
            model.put("rubros", getRubros());
        } catch (Exception e) {
            model.put("donantesPage", vacia);
            model.put("depositosPage", vacia);
            model.put("currentQ", q == null ? "" : q);
            model.put("pageWindow",      pageWindow(page, 0));
            model.put("depositosWindow", pageWindow(page, 0));
            model.put("currentSize", 0);
            model.put("tipoOrganizaciones", List.of());
            model.put("rubros", List.of());
            model.put("errorMessage", "Ocurrio un error, puede ser que donaciones service esté caido");
        }

        try {
            Pagina<CamionDTO> camionesPage = "camiones".equals(activa)
                    ? findCamionesPaginados(page, size)
                    : new Pagina<>(List.of(), page, size, 0);
            model.put("camionesPage", camionesPage);
            model.put("camionesWindow", pageWindow(camionesPage.numeroPag(), camionesPage.totalPag()));
        } catch (Exception e) {
            model.put("camionesPage", vacia);
            model.put("camionesWindow", pageWindow(page, 0));
            model.put("warningMessage", "Ocurrio un error, puede ser que logistica service esté caido");
        }

        model.put("activeSection", activa);
        model.put("topbarTitle", TITULOS.get(activa));
        model.put("tipoDonante", tipoDonante);
        model.put("fechaMinNacimiento", FECHA_NACIMIENTO_MINIMA);
        model.put("fechaMaxNacimiento", LocalDate.now().minusYears(EDAD_MINIMA));

        boolean esMetricas = "metricas".equals(activa);
        List<MesOpcionDTO> meses = esMetricas ? findAllMeses() : List.of();
        String mesSeleccionado = normalizarMes(mes, meses);

        model.put("meses", meses);
        model.put("mesSeleccionado", mesSeleccionado);

        try {
            model.put("rankingActual",    esMetricas ? findRankingDelMes(mesSeleccionado) : List.of());
            model.put("rankingHistorial", esMetricas ? findRankingHistorial() : List.of());
        } catch (Exception e) {
            model.put("rankingActual",    List.of());
            model.put("rankingHistorial", List.of());
            model.put("warningMessage", "Ocurrio un error, puede ser que incentivo service esté caido");
        }

        if ("depositos".equals(activa)){
            try {
                model.put("categoriasAdmin", findCategoriasAdmin());
            } catch (Exception e) {
                model.put("categoriasAdmin", List.of());
                model.put("errorMessage", "Ocurrio un error, puede ser que donaciones service esté caido");
            }
        }

        return model;
    }

    private String normalizarAlgoritmo(String algoritmo, List<String> disponibles) {
        if (algoritmo == null || algoritmo.isBlank())
            return AdminMapper.ALGORITMO_TODOS;
        if (AdminMapper.ALGORITMO_TODOS.equals(algoritmo))
            return AdminMapper.ALGORITMO_TODOS;
        return disponibles.contains(algoritmo) ? algoritmo : AdminMapper.ALGORITMO_TODOS;
    }

    // si no viene o no esta entre los disponibles se muestra el mas reciente que da incentivos
    // (el ultimo mes cerrado: el ranking se arma al cierre de cada mes)
    private String normalizarMes(String mes, List<MesOpcionDTO> disponibles) {
        String porDefecto = disponibles.isEmpty()
                ? YearMonth.now().minusMonths(1).toString()
                : disponibles.get(0).valor();
        if (mes == null || mes.isBlank())
            return porDefecto;
        return disponibles.stream().anyMatch(m -> m.valor().equals(mes)) ? mes : porDefecto;
    }

    // ventana numerada de paginas: primera, actual ± 1, ultima; null = ellipsis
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

    public Pagina<DonanteResponse> findDonantesPaginados(int page, int size, String q) {
        UriComponentsBuilder ub = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/donantes")
                .queryParam("page", page)
                .queryParam("size", size);
        if (q != null && !q.isBlank())
            ub.queryParam("q", q.trim());

        Pagina<DonanteResponse> response = clientApiCaller.get(ub.build().toUri(),
                new ParameterizedTypeReference<Pagina<DonanteResponse>>() {});
        return response != null ? response : new Pagina<>(List.of(), page, size, 0);
    }

    public void crearDonante(CrearDonanteDTO form) {
        String tipoDonante = form.tipoDonante().toUpperCase();
        DireccionRequest dirDto = validarDireccion(form.direccion());
        UsuarioRequest usrDto = new UsuarioRequest(form.email(), form.contrasena());

        DonanteRequestCreate donanteReq;

        if ("HUMANO".equals(tipoDonante)) {
            validarFechaNacimiento(form.fechaNacimiento());
            donanteReq = new DonanteRequestCreate(
                    form.nombre(), form.apellido(), form.fechaNacimiento(), form.genero(),
                    null, null, null,
                    tipoDonante, form.email(), form.documento(), dirDto, usrDto, true
            );
        } else {
            donanteReq = new DonanteRequestCreate(
                    null, null, null, null,
                    form.razonSocial(),
                    form.tipoOrganizacion() == null || form.tipoOrganizacion().isBlank() ? null : form.tipoOrganizacion(),
                    form.rubro() == null || form.rubro().isBlank() ? null : form.rubro(),
                    tipoDonante, form.email(), form.documento(), dirDto, usrDto, true
            );
        }

        URI donanteUri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/donantes")
                .build().toUri();
        clientApiCaller.post(donanteUri, donanteReq, DonanteResponse.class);
    }

    private DireccionRequest validarDireccion(String direccion) {
        if(direccion == null || direccion.isBlank())
            throw new BadRequestException("la dirección es inválida");

        String[] partes = direccion.split(",");
        if(partes.length != 2)
            throw new BadRequestException("No se utilizo el formato Calle dirección, provincia");

        String calle = partes[0].replaceAll("\\d", "").trim();
        Long altura = Long.parseLong(partes[0].replaceAll("[^0-9]", ""));
        String provincia = partes[1].replaceAll("[^\\p{L}\\s]", "").trim().replaceAll("\\s+", " ");

        return new DireccionRequest(provincia, calle, altura);
    }

    private void validarFechaNacimiento(LocalDate fechaNacimiento) {
        if (fechaNacimiento == null
                || fechaNacimiento.isBefore(FECHA_NACIMIENTO_MINIMA)
                || fechaNacimiento.isAfter(LocalDate.now().minusYears(EDAD_MINIMA)))
            throw new BadRequestException(
                    "la fecha de nacimiento debe ser posterior a 1900 y corresponder a una persona mayor de 18 años");
    }

    // importar es una accion del admin: va con su token (clientApiCaller), no con el del servicio
    public List<ImportacionFilaDTO> previewImportacion(byte[] contenido, String nombreArchivo) {
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/importador/preview")
                .build().toUri();

        List<ImportacionFilaDTO> filas = clientApiCaller.postMultipart(
                uri,
                "archivo",
                nombreArchivo,
                contenido,
                MediaType.parseMediaType("text/csv"),
                new ParameterizedTypeReference<List<ImportacionFilaDTO>>() {});
        return filas != null ? filas : List.of();
    }

    // se manda de a lotes de 500 para no armar un request ni una transaccion gigante en donaciones.
    // si un lote falla se corta ahi y las filas que faltan quedan en la vista previa para reintentar
    public ResultadoImportacionDTO confirmarImportacion(List<ImportacionFilaDTO> filas) {
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/importador/confirmar")
                .build().toUri();

        // las invalidas donaciones las descarta igual, no tiene sentido mandarlas
        List<ImportacionFilaDTO> validas = filas.stream()
                .filter(f -> !ESTADO_INVALIDO.equals(f.estado()))
                .toList();
        if (validas.isEmpty())
            throw new BadRequestException("todas las filas seleccionadas son inválidas");

        int creados = 0;
        int actualizados = 0;
        for (int i = 0; i < validas.size(); i += TAMANO_LOTE_IMPORTACION) {
            List<ImportacionFilaDTO> lote = validas.subList(i, Math.min(i + TAMANO_LOTE_IMPORTACION, validas.size()));
            try {
                ImportacionConfirmResponse res = clientApiCaller.post(uri, lote,
                        new ParameterizedTypeReference<ImportacionConfirmResponse>() {});
                if (res != null) {
                    creados += res.creados();
                    actualizados += res.actualizados();
                }
            } catch (Exception e) {
                System.err.println("[AdminService] error al importar el lote que empieza en la fila "
                        + (lote.getFirst().indice() + 1) + ": " + e.getMessage());
                return new ResultadoImportacionDTO(creados, actualizados, validas.subList(0, i), false);
            }
        }
        return new ResultadoImportacionDTO(creados, actualizados, filas, true);
    }

    public Pagina<ImportacionFilaDTO> paginarImportPreview(List<ImportacionFilaDTO> filas, int page, int size) {
        List<ImportacionFilaDTO> lista = filas != null ? filas : List.of();
        int tamano = size > 0 ? size : 10;
        int totalPag = (int) Math.ceil((double) lista.size() / tamano);
        int pagina = totalPag == 0 ? 0 : Math.clamp(page, 0, totalPag - 1);
        int from = Math.min(pagina * tamano, lista.size());
        int to = Math.min(from + tamano, lista.size());
        return new Pagina<>(lista.subList(from, to), pagina, tamano, totalPag);
    }

    public void crearDonacion(CrearDonacionDTO form) {
        List<BienRequestCreate> bienes = new ArrayList<>();
        if (form.bienes() != null) {
            for (BienFormDTO b : form.bienes()) {
                String mediaId = null;
                if (b.foto() != null && !b.foto().isEmpty()) {
                    URI imgUri = UriComponentsBuilder.fromUriString(donacionesUrl)
                            .path("/imagenes")
                            .build().toUri();
                    mediaId = clientApiCaller.postImg(imgUri, b.foto(), String.class);
                }
                bienes.add(new BienRequestCreate(
                        b.subCategoriaId(),
                        mediaId,
                        b.descripcion(),
                        b.cantidad(),
                        b.pesoKG(),
                        b.volumenM3(),
                        b.estadoUso(),
                        b.vencimiento()
                ));
            }
        }
        Long donanteId = buscarDonantePorUsername(form.donanteUsername()).id();
        Long representanteId = form.representanteUsername() == null || form.representanteUsername().isBlank()
                ? null
                : buscarDonantePorUsername(form.representanteUsername()).id();

        DonacionRequestCreate req = new DonacionRequestCreate(
                donanteId,
                representanteId,
                form.descripcion(),
                bienes
        );
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/donaciones")
                .build().toUri();
        clientApiCaller.post(uri, req, Void.class);
    }

    private DonanteResponse buscarDonantePorUsername(String username) {
        if (username == null || username.isBlank())
            throw new BadRequestException("el username del donante es obligatorio");

        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/donantes/username/{username}")
                .buildAndExpand(username.trim())
                .encode()
                .toUri();
        DonanteResponse donante = clientApiCaller.get(uri, DonanteResponse.class);
        if (donante == null)
            throw new BadRequestException("no se encontró un donante con ese username");
        return donante;
    }

    public List<CategoriaDTOAdmin> findCategoriasAdmin() {
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/categorias")
                .queryParam("size", 1000)
                .build().toUri();
        Pagina<CategoriaResponse> catPage = clientApiCaller.get(uri,
                new ParameterizedTypeReference<Pagina<CategoriaResponse>>() {});
        return catPage != null && catPage.elementos() != null
                ? catPage.elementos().stream()
                    .map(c -> new CategoriaDTOAdmin(c.id(), c.descripcion(), c.atributo()))
                    .toList()
                : List.of();
    }

    public List<SubCategoriaResponse> findSubcategoriasPorCategoria(Long categoriaId) {
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/subcategorias")
                .queryParam("catId", categoriaId)
                .queryParam("size", 1000)
                .build().toUri();
        Pagina<SubCategoriaResponse> page = clientApiCaller.get(uri,
                new ParameterizedTypeReference<Pagina<SubCategoriaResponse>>() {});
        return page != null && page.elementos() != null ? page.elementos() : List.of();
    }
    public Pagina<SubDonacionResponse> findDepositosPaginados(int page, int size) {
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/donaciones/subdonaciones")
                .queryParam("estados", "Deposito,Vencido,ListoEntrega,Asignado")
                .queryParam("page", page)
                .queryParam("size", size)
                .build().toUri();

        Pagina<SubDonacionResponse> response = clientApiCaller.get(uri,
                new ParameterizedTypeReference<Pagina<SubDonacionResponse>>() {});
        return response != null ? response : new Pagina<>(List.of(), page, size, 0);
    }

    public void actualizarEstadoSubDonacion(Long subDonacionId, Long usuarioId, String estado, String razon) {
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/donaciones/subdonaciones/{id}/estado")
                .buildAndExpand(subDonacionId)
                .toUri();
        clientApiCaller.post(uri,
                new EstadoSubDonacionRequest(usuarioId, estado, razon),
                Void.class);
    }

    // meses que tienen ranking en incentivos (el ultimo cerrado + los ya generados), formato yyyy-MM
    public List<MesOpcionDTO> findAllMeses() {
        List<String> periodos;
        try {
            URI uri = UriComponentsBuilder.fromUriString(incentivosUrl)
                    .path("/incentivos-service/ranking/periodos")
                    .build().toUri();
            periodos = clientApiCaller.get(uri, new ParameterizedTypeReference<List<String>>() {});
        } catch (Exception e) {
            periodos = null;
        }
        // si incentivos no responde dejamos al menos el ultimo mes cerrado
        if (periodos == null || periodos.isEmpty())
            periodos = List.of(YearMonth.now().minusMonths(1).toString());

        return periodos.stream()
                .map(p -> new MesOpcionDTO(p, formatearPeriodo(p)))
                .toList();
    }

    public Pagina<AsignacionViewDTO> findAsignacionesPaginadas(int page, int size, String algoritmo) {
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/asignaciones")
                .queryParam("page", page)
                .queryParam("size", size)
                .build().toUri();

        Pagina<RankingResponse> response = clientApiCaller.get(uri,
                new ParameterizedTypeReference<Pagina<RankingResponse>>() {});
        if (response == null)
            return new Pagina<>(List.of(), page, size, 0);

        List<AsignacionViewDTO> elementos = response.elementos() == null
                ? List.of()
                : response.elementos().stream().map(r -> AdminMapper.toAsignacionView(r, algoritmo)).toList();
        return new Pagina<>(elementos, response.numeroPag(), response.tamanoPag(), response.totalPag());
    }

    public List<String> getAlgoritmos() {
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/asignaciones/algoritmos")
                .build().toUri();
        List<String> response = clientApiCaller.get(uri, new ParameterizedTypeReference<List<String>>() {});
        return response != null ? response : List.of();
    }

    public void ejecutarMatchmaking() {
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/asignaciones/matchmaking")
                .build().toUri();
        clientApiCaller.post(uri, Void.class);
    }

    public void asignar(Long usuarioId, Long pedidoId, Long subDonacionId) {
        URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/necesidades/{id}/subdonaciones")
                .buildAndExpand(pedidoId)
                .toUri();
        clientApiCaller.post(uri, new AsignacionPedidoRequest(usuarioId, subDonacionId), Void.class);
    }

    public Pagina<CamionDTO> findCamionesPaginados(int page, int size) {
        URI uri = UriComponentsBuilder.fromUriString(logisticaUrl)
                .path("/camiones")
                .queryParam("page", page)
                .queryParam("size", size)
                .build().toUri();

        Pagina<CamionResponse> response = clientApiCaller.get(uri,
                new ParameterizedTypeReference<Pagina<CamionResponse>>() {});
        if (response == null)
            return new Pagina<>(List.of(), page, size, 0);

        List<CamionDTO> elementos = response.elementos() == null
                ? List.of()
                : response.elementos().stream().map(AdminMapper::toCamionDTO).toList();
        return new Pagina<>(elementos, response.numeroPag(), response.tamanoPag(), response.totalPag());
    }

    public void crearCamion(CamionCreateRequest camion) {
        URI uri = UriComponentsBuilder.fromUriString(logisticaUrl)
                .path("/camiones")
                .build().toUri();
        clientApiCaller.post(uri, camion, CamionResponse.class);
    }

    public void actualizarCamion(Long usuarioId, CamionUpdateRequest camion) {
        URI uri = UriComponentsBuilder.fromUriString(logisticaUrl)
                .path("/camiones/{usuarioId}")
                .buildAndExpand(usuarioId)
                .toUri();
        clientApiCaller.put(uri, camion, CamionResponse.class);
    }

    public void eliminarCamion(Long usuarioId) {
        URI uri = UriComponentsBuilder.fromUriString(logisticaUrl)
                .path("/camiones/{usuarioId}")
                .buildAndExpand(usuarioId)
                .toUri();
        clientApiCaller.delete(uri);
    }

    public List<RankingDTO> findRankingActual() {
        URI uri = UriComponentsBuilder.fromUriString(incentivosUrl)
                .path("/incentivos-service/ranking/actual")
                .build().toUri();

        RankingIncentivosResponse response = clientApiCaller.get(uri, RankingIncentivosResponse.class);
        return toRankingDTOs(response);
    }

    public List<RankingDTO> findRankingDelMes(String periodo) {
        URI uri = UriComponentsBuilder.fromUriString(incentivosUrl)
                .path("/incentivos-service/ranking/{periodo}")
                .buildAndExpand(periodo)
                .toUri();

        RankingIncentivosResponse response = clientApiCaller.get(uri, RankingIncentivosResponse.class);
        return toRankingDTOs(response);
    }

    public List<RankingDTO> findRankingHistorial() {
        URI uri = UriComponentsBuilder.fromUriString(incentivosUrl)
                .path("/incentivos-service/ranking/historial")
                .queryParam("page", 0)
                .queryParam("size", 12)
                .build().toUri();

        PaginaRanking<RankingIncentivosResponse> page = clientApiCaller.get(
                uri, new ParameterizedTypeReference<PaginaRanking<RankingIncentivosResponse>>() {});

        if (page == null || page.content() == null) return List.of();

        return page.content().stream()
                .flatMap(r -> toRankingDTOs(r).stream())
                .toList();
    }

    private List<RankingDTO> toRankingDTOs(RankingIncentivosResponse response) {
        if (response == null || response.top() == null) return List.of();

        String mes = formatearPeriodo(response.periodo());
        return response.top().stream()
                .map(e -> new RankingDTO(e.donanteId(), e.nombre(), e.misionesCumplidas(), mes))
                .toList();
    }

    private String formatearPeriodo(String periodo) {
        if (periodo == null || periodo.isBlank()) return "";
        try {
            YearMonth ym = YearMonth.parse(periodo);                 // "2026-10"
            String txt = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", new Locale("es", "AR")));
            return txt.substring(0, 1).toUpperCase(new Locale("es", "AR")) + txt.substring(1);
        } catch (Exception e) {
            return periodo;
        }
    }


    public List<String> getTiposOrganizacion() {
        URI uri = UriComponentsBuilder
                .fromUriString(donacionesUrl)
                .path("/donantes/organizaciones")
                .build()
                .toUri();

        return serverApiCaller.get(uri, new ParameterizedTypeReference<List<String>>(){});

    }
    public List<String> getRubros() {
        URI uri = UriComponentsBuilder
                .fromUriString(donacionesUrl)
                .path("/donantes/rubros")
                .build()
                .toUri();

        return serverApiCaller.get(uri, new ParameterizedTypeReference<>() {});
    }
}

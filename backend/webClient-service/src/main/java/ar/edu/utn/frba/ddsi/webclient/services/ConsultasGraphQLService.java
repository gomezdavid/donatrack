package ar.edu.utn.frba.ddsi.webclient.services;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.ColumnaConsultaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.ColumnaConsultaDTO.Tipo;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.FiltroConsultaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.ResultadoConsultaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.graphql.RespuestaGraphQL;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;

// pantalla de consultas del admin: listados de subdonaciones (donaciones) y entregas (logistica)
// por graphql. Las columnas que tilda el admin son los campos que se piden, asi cada servicio
// solo busca lo que se va a mostrar (si no se tilda el camion, logistica ni lo consulta).
// La consulta se arma solo con campos del catalogo; lo que escribe el usuario viaja en variables
@Service
@RequiredArgsConstructor
public class ConsultasGraphQLService {

    private final ClientApiCaller clientApiCaller;

    @Value("${donaciones.service.url}")
    private String donacionesUrl;

    @Value("${logistica.service.url}")
    private String logisticaUrl;

    public static final List<Integer> TAMANOS = List.of(10, 20, 50);
    private static final int LARGO_MAXIMO_TEXTO = 100;
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /* ── catalogo ──────────────────────────────────────────── */

    public enum Fuente {
        SUBDONACIONES("subdonaciones", "Subdonaciones", "SubDonacionGraphQLFilter", false,
                List.of(
                        columna("id", "Id", "id", Tipo.TEXTO),
                        columna("estado", "Estado", "estado", Tipo.ESTADO),
                        columna("fechaAlta", "Alta", "fechaAlta", Tipo.FECHA_HORA),
                        columna("donante", "Donante", "donanteNombre", Tipo.TEXTO),
                        columna("beneficiario", "Entidad", "beneficiarioNombre", Tipo.TEXTO),
                        columna("categoria", "Categoría", "subCategoria.categoria.descripcion", Tipo.TEXTO),
                        columna("subcategoria", "Subcategoría", "subCategoria.descripcion", Tipo.TEXTO),
                        columna("cantidad", "Cantidad", "cantidad", Tipo.NUMERO),
                        columna("unidad", "Unidad", "subCategoria.unidad", Tipo.TEXTO),
                        columna("peso", "Peso (kg)", "pesoKG", Tipo.NUMERO),
                        columna("volumen", "Volumen (m³)", "volumenM3", Tipo.NUMERO),
                        columna("vencimiento", "Vence", "vencimiento", Tipo.FECHA),
                        columna("donacion", "Donación", "donacion.descripcion", Tipo.TEXTO),
                        columna("necesidad", "Necesidad", "necesidad.descripcion", Tipo.TEXTO),
                        columna("bienes", "Bienes", "bienes.descripcion", Tipo.TEXTO)),
                List.of("id", "estado", "donante", "subcategoria", "cantidad", "vencimiento"),
                estados(
                        "Deposito", "En depósito",
                        "Asignado", "Asignada",
                        "ListoEntrega", "Lista para entregar",
                        "EnTraslado", "En traslado",
                        "Entregado", "Entregada",
                        "EntregaFallida", "Entrega fallida",
                        "Vencido", "Vencida")),

        ENTREGAS("entregas", "Entregas", "EntregaGraphQLFilter", true,
                List.of(
                        columna("id", "Id", "id", Tipo.TEXTO),
                        columna("codigo", "Código", "deliveryCode", Tipo.TEXTO),
                        columna("estado", "Estado", "estado", Tipo.ESTADO),
                        columna("direccion", "Dirección", "direccion", Tipo.TEXTO),
                        columna("cantidad", "Cantidad", "cantidad", Tipo.NUMERO),
                        columna("peso", "Peso (kg)", "pesoKg", Tipo.NUMERO),
                        columna("volumen", "Volumen (m³)", "volumenM3", Tipo.NUMERO),
                        columna("donante", "Donante (id)", "donanteId", Tipo.TEXTO),
                        columna("beneficiario", "Entidad (id)", "beneficiarioId", Tipo.TEXTO),
                        columna("camion", "Camión", "camion.patente", Tipo.TEXTO),
                        columna("fechaAlta", "Alta", "fechaAlta", Tipo.FECHA_HORA),
                        columna("fechaModificacion", "Última modificación", "fechaModificacion", Tipo.FECHA_HORA)),
                List.of("id", "estado", "direccion", "camion", "fechaAlta"),
                estados(
                        "PENDIENTE", "Pendiente",
                        "ASIGNADA", "Asignada",
                        "EN_TRASLADO", "En traslado",
                        "ENTREGADA", "Entregada",
                        "NO_RECIBIDA", "No recibida"));

        private final String clave;
        private final String titulo;
        private final String tipoFiltro;
        private final boolean deLogistica;
        private final List<ColumnaConsultaDTO> columnas;
        private final List<String> porDefecto;
        private final Map<String, String> estados;

        Fuente(String clave, String titulo, String tipoFiltro, boolean deLogistica,
               List<ColumnaConsultaDTO> columnas, List<String> porDefecto, Map<String, String> estados) {
            this.clave = clave;
            this.titulo = titulo;
            this.tipoFiltro = tipoFiltro;
            this.deLogistica = deLogistica;
            this.columnas = columnas;
            this.porDefecto = porDefecto;
            this.estados = estados;
        }

        public String getClave() { return clave; }
        public String getTitulo() { return titulo; }

        public static Fuente de(String clave) {
            for (Fuente fuente : values())
                if (fuente.clave.equalsIgnoreCase(clave == null ? "" : clave.trim())) return fuente;
            return SUBDONACIONES;
        }
    }

    private static ColumnaConsultaDTO columna(String clave, String titulo, String ruta, Tipo tipo) {
        return new ColumnaConsultaDTO(clave, titulo, ruta, tipo);
    }

    private static Map<String, String> estados(String... valorYEtiqueta) {
        Map<String, String> estados = new LinkedHashMap<>();
        for (int i = 0; i < valorYEtiqueta.length; i += 2) estados.put(valorYEtiqueta[i], valorYEtiqueta[i + 1]);
        return estados;
    }

    /* ── pantalla ──────────────────────────────────────────── */

    public Map<String, Object> cargarPantalla(FiltroConsultaDTO pedido) {
        Fuente fuente = Fuente.de(pedido.fuente());
        List<ColumnaConsultaDTO> elegidas = columnasElegidas(fuente, pedido.columnas());
        int tamano = TAMANOS.contains(pedido.size()) ? pedido.size() : TAMANOS.getFirst();
        int pagina = Math.max(pedido.page(), 0);

        String estado = pedido.estado() != null && fuente.estados.containsKey(pedido.estado()) ? pedido.estado() : null;
        String texto = pedido.texto() == null || pedido.texto().isBlank() ? null : pedido.texto().trim();
        if (texto != null && texto.length() > LARGO_MAXIMO_TEXTO) texto = texto.substring(0, LARGO_MAXIMO_TEXTO);

        List<String> errores = new ArrayList<>();
        String fechaDesde = fechaValida(pedido.fechaDesde(), "desde", errores);
        String fechaHasta = fechaValida(pedido.fechaHasta(), "hasta", errores);

        Map<String, Object> filtro = new LinkedHashMap<>();
        if (estado != null) filtro.put("estado", estado);
        if (fechaDesde != null) filtro.put("fechaDesde", fechaDesde);
        if (fechaHasta != null) filtro.put("fechaHasta", fechaHasta);
        if (texto != null) filtro.put("texto", texto);

        ResultadoConsultaDTO resultado = errores.isEmpty()
                ? consultar(fuente, elegidas, filtro, pagina, tamano)
                : new ResultadoConsultaDTO(elegidas, List.of(), pagina, tamano, 0, armarConsulta(fuente, elegidas), String.join(" ", errores));

        Map<String, Object> model = new LinkedHashMap<>();
        model.put("activeSection", "consultas");
        model.put("topbarTitle", "Consultas");
        model.put("fuentes", Fuente.values());
        model.put("fuente", fuente.clave);
        model.put("columnasDisponibles", fuente.columnas);
        model.put("columnasElegidas", elegidas.stream().map(ColumnaConsultaDTO::clave).toList());
        model.put("estados", fuente.estados);
        model.put("estadoActual", estado);
        model.put("fechaDesde", fechaDesde);
        model.put("fechaHasta", fechaHasta);
        model.put("texto", texto);
        model.put("tamanos", TAMANOS);
        model.put("resultado", resultado);
        return model;
    }

    // solo claves del catalogo y en el orden del catalogo; si no queda ninguna, las de siempre
    private static List<ColumnaConsultaDTO> columnasElegidas(Fuente fuente, List<String> pedidas) {
        Set<String> claves = new LinkedHashSet<>(pedidas == null || pedidas.isEmpty() ? fuente.porDefecto : pedidas);
        List<ColumnaConsultaDTO> elegidas = fuente.columnas.stream().filter(c -> claves.contains(c.clave())).toList();
        if (!elegidas.isEmpty()) return elegidas;
        return fuente.columnas.stream().filter(c -> fuente.porDefecto.contains(c.clave())).toList();
    }

    private static String fechaValida(String valor, String cual, List<String> errores) {
        if (valor == null || valor.isBlank()) return null;
        try {
            return LocalDate.parse(valor.trim()).toString();
        } catch (DateTimeParseException e) {
            errores.add("La fecha " + cual + " no es válida.");
            return null;
        }
    }

    /* ── graphql ───────────────────────────────────────────── */

    private ResultadoConsultaDTO consultar(Fuente fuente, List<ColumnaConsultaDTO> columnas,
                                           Map<String, Object> filtro, int pagina, int tamano) {
        String consulta = armarConsulta(fuente, columnas);
        Map<String, Object> variables = new LinkedHashMap<>();
        variables.put("filtro", filtro);
        variables.put("pagina", pagina);
        variables.put("tamano", tamano);

        RespuestaGraphQL respuesta;
        try {
            URI uri = URI.create((fuente.deLogistica ? logisticaUrl : donacionesUrl) + "/graphql");
            respuesta = clientApiCaller.post(uri, Map.of("query", consulta, "variables", variables),
                    new ParameterizedTypeReference<RespuestaGraphQL>() {});
        } catch (RuntimeException e) {
            System.err.println("[ConsultasGraphQLService] error al consultar " + fuente.clave + ": " + e.getMessage());
            String servicio = fuente.deLogistica ? "logística" : "donaciones";
            return sinFilas(columnas, pagina, tamano, consulta,
                    "No se pudo hacer la consulta, puede ser que el servicio de " + servicio + " esté caído.");
        }

        if (respuesta == null)
            return sinFilas(columnas, pagina, tamano, consulta, "El servicio no devolvió respuesta.");
        if (respuesta.errors() != null && !respuesta.errors().isEmpty())
            return sinFilas(columnas, pagina, tamano, consulta, mensajeDeError(respuesta.errors().getFirst()));

        Map<String, Object> pag = respuesta.data() != null ? comoMapa(respuesta.data().get(fuente.clave)) : null;
        if (pag == null)
            return sinFilas(columnas, pagina, tamano, consulta, "La respuesta no trae datos.");

        List<List<String>> filas = new ArrayList<>();
        if (pag.get("elementos") instanceof List<?> elementos)
            for (Object elemento : elementos) {
                List<String> fila = new ArrayList<>();
                for (ColumnaConsultaDTO columna : columnas)
                    fila.add(formatear(valorEn(elemento, columna.ruta().split("\\.")), columna, fuente));
                filas.add(fila);
            }

        return new ResultadoConsultaDTO(columnas, filas,
                entero(pag.get("numeroPag"), pagina), entero(pag.get("tamanoPag"), tamano),
                entero(pag.get("totalPag"), 0), consulta, null);
    }

    // la seleccion sale de las rutas de las columnas: "subCategoria.descripcion" y
    // "subCategoria.categoria.descripcion" quedan en un solo subCategoria { ... }.
    // totalPag se pide porque la pantalla pagina; totalElementos no, asi no se cuenta de mas
    static String armarConsulta(Fuente fuente, List<ColumnaConsultaDTO> columnas) {
        Nodo raiz = new Nodo();
        for (ColumnaConsultaDTO columna : columnas) {
            Nodo actual = raiz;
            for (String campo : columna.ruta().split("\\."))
                actual = actual.hijos.computeIfAbsent(campo, c -> new Nodo());
        }
        return "query Consulta($filtro: " + fuente.tipoFiltro + ", $pagina: Int, $tamano: Int) {\n"
                + "  " + fuente.clave + "(filtro: $filtro, pagina: $pagina, tamano: $tamano) {\n"
                + "    numeroPag tamanoPag totalPag\n"
                + "    elementos { " + raiz.seleccion() + " }\n"
                + "  }\n"
                + "}";
    }

    private static final class Nodo {
        private final Map<String, Nodo> hijos = new LinkedHashMap<>();

        String seleccion() {
            StringJoiner campos = new StringJoiner(" ");
            hijos.forEach((campo, nodo) ->
                    campos.add(nodo.hijos.isEmpty() ? campo : campo + " { " + nodo.seleccion() + " }"));
            return campos.toString();
        }
    }

    private static String mensajeDeError(RespuestaGraphQL.ErrorGraphQL error) {
        return switch (error.clasificacion()) {
            case "FORBIDDEN", "UNAUTHORIZED" -> "No tenés permiso para hacer esta consulta.";
            case "BAD_REQUEST", "ValidationError" -> "La consulta no es válida: " + error.message();
            default -> "La consulta falló: " + error.message();
        };
    }

    /* ── respuesta → celdas ────────────────────────────────── */

    // recorre la ruta; si en el camino hay una lista (ej. bienes) junta los valores de cada uno
    private static Object valorEn(Object actual, String[] ruta) {
        return valorEn(actual, ruta, 0);
    }

    private static Object valorEn(Object actual, String[] ruta, int desde) {
        if (actual == null || desde == ruta.length) return actual;
        if (actual instanceof List<?> lista) {
            List<Object> valores = new ArrayList<>();
            for (Object item : lista) {
                Object valor = valorEn(item, ruta, desde);
                if (valor != null) valores.add(valor);
            }
            return valores;
        }
        Map<String, Object> mapa = comoMapa(actual);
        return mapa == null ? null : valorEn(mapa.get(ruta[desde]), ruta, desde + 1);
    }

    private static String formatear(Object valor, ColumnaConsultaDTO columna, Fuente fuente) {
        if (valor == null) return "—";
        if (valor instanceof List<?> lista) {
            if (lista.isEmpty()) return "—";
            StringJoiner juntos = new StringJoiner(", ");
            lista.forEach(v -> juntos.add(formatear(v, columna, fuente)));
            return juntos.toString();
        }
        String texto = valor.toString();
        try {
            return switch (columna.tipo()) {
                case NUMERO -> valor instanceof Number numero
                        ? new BigDecimal(numero.toString()).stripTrailingZeros().toPlainString()
                        : texto;
                case FECHA -> LocalDate.parse(texto).format(FORMATO_FECHA);
                case FECHA_HORA -> LocalDateTime.parse(texto).format(FORMATO_FECHA_HORA);
                case ESTADO -> fuente.estados.getOrDefault(texto, texto);
                case TEXTO -> texto;
            };
        } catch (DateTimeParseException | NumberFormatException e) {
            return texto;
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> comoMapa(Object valor) {
        return valor instanceof Map<?, ?> mapa ? (Map<String, Object>) mapa : null;
    }

    private static int entero(Object valor, int siFalta) {
        return valor instanceof Number numero ? numero.intValue() : siFalta;
    }

    private static ResultadoConsultaDTO sinFilas(List<ColumnaConsultaDTO> columnas, int pagina, int tamano,
                                                 String consulta, String error) {
        return new ResultadoConsultaDTO(columnas, List.of(), pagina, tamano, 0, consulta, error);
    }
}

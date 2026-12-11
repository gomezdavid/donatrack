package ar.edu.utn.frba.ddsi.incentivos.models.entities.mision;


import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class FactoryCategorias {

    private static final List<DefinicionCategoria> DEFINICIONES = List.of(
            categoria("Colaborador",
                    mision("Primer aporte", "Doná en al menos una categoría", 1, TipoProgreso.COMPLETITUD),
                    mision("Mano amiga", "Hacé una donación de 10 o más unidades", 10, TipoProgreso.HABIL_DONADOR),
                    mision("En marcha", "Doná dos meses seguidos", 2, TipoProgreso.RACHA)),
            categoria("Sostenedor",
                    mision("Llegan bien", "Que 3 de tus donaciones lleguen a una entidad", 3, TipoProgreso.DONACIONES_EXITOSAS),
                    mision("Variedad", "Doná en 3 categorías distintas", 3, TipoProgreso.COMPLETITUD),
                    mision("Constante", "Doná cuatro meses seguidos", 4, TipoProgreso.RACHA)),
            categoria("Transformador",
                    mision("Impacto real", "Que 4 de tus donaciones lleguen a una entidad", 4, TipoProgreso.DONACIONES_EXITOSAS),
                    mision("Gran donador", "Hacé una donación de 100 o más unidades", 100, TipoProgreso.HABIL_DONADOR),
                    mision("Año completo", "Doná todos los meses durante un año", 12, TipoProgreso.RACHA))
    );

    private static DefinicionCategoria categoria(String nombre, DefinicionMision... misiones) {
        DefinicionCategoria c = new DefinicionCategoria();
        c.setNombre(nombre);
        c.setMisiones(new ArrayList<>(List.of(misiones)));
        for (DefinicionMision m : misiones) m.setCategoria(c);
        return c;
    }

    private static DefinicionMision mision(String nombre, String descripcion, Integer objetivo, TipoProgreso tipo) {
        DefinicionMision m = new DefinicionMision();
        m.setNombre(nombre);
        m.setDescripcion(descripcion);
        m.setObjetivo(objetivo);
        m.setTipoProgreso(tipo);
        return m;
    }

    public static List<DefinicionCategoria> getDefiniciones() { return DEFINICIONES; }

//    public static List<ProgresoCategoria> crearProgresos() {
//        return DEFINICIONES.stream()
//                .map(ProgresoCategoria::new)
//                .collect(Collectors.toList());
//    }
}
package ar.edu.utn.frba.ddsi.donaciones.models.entities.generador;

import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.BienRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.DonacionMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


public class SubDonacionesGenerator {

    private static List<List<Bien>> agruparBienes(
            SubCategoria subCategoria,
            List<Bien> bienes
    ) {
        List<List<Bien>> grupos = new ArrayList<>();

        Categoria categoria = subCategoria.getCategoria();

        bienes.forEach(bien -> {
            Bien.validarBien(bien, categoria);

            List<Bien> grupoRepetido = grupos
                    .stream()
                    .filter(grupo -> Bien.sePuedenCombinar(grupo.getFirst(), bien, categoria))
                    .findFirst()
                    .orElse(null);

            if (grupoRepetido == null) {
                List<Bien> nuevoGrupo = new ArrayList<>();
                nuevoGrupo.add(bien);
                grupos.add(nuevoGrupo);
            } else
                grupoRepetido.add(bien);
        });

        return grupos;
    }

    private static SubDonacion crearSubDonacion(
            Donacion donacion,
            SubCategoria subCategoria,
            List<Bien> bienes
    ) {
        Double cantidad = 0.0, peso = 0.0, volumen = 0.0;

        SubDonacion subDonacion = SubDonacion
                .builder()
                .donacion(donacion)
                .subCategoria(subCategoria)
                .bienes(bienes)
                .historial(new ArrayList<>())
                .build();

        for (Bien bien : bienes) {
            cantidad += bien.getCantidad();
            peso     += bien.getPesoKg();
            volumen  += bien.getVolumenM3();
            bien.setSubDonacion(subDonacion);
        }

        subDonacion.setCantidad(cantidad);
        subDonacion.setPesoKg(peso);
        subDonacion.setVolumenM3(volumen);

        return subDonacion;
    }

    public static void crearSubDonaciones(
            Donacion donacion,
            List<BienRequestCreate> requests,
            Map<Long, SubCategoria> subCategorias
    ) {
        List<SubDonacion> subDonaciones = new ArrayList<>();

        Map<Long, List<BienRequestCreate>> requestsXSubCategorias = requests.stream()
                .collect(Collectors.groupingBy(BienRequestCreate::subCategoriaId));

        requestsXSubCategorias.forEach((subCatId, bienes) -> {
            SubCategoria subCategoria = subCategorias.get(subCatId);

            List<Bien> bienesTotales = bienes.stream().map(DonacionMapper::toEntity).toList();

            List<List<Bien>> bienesAgrupados = agruparBienes(subCategoria, bienesTotales);

            bienesAgrupados.forEach(grupo -> subDonaciones.add(crearSubDonacion(donacion, subCategoria, grupo)));
        });
        donacion.setSubDonaciones(subDonaciones);
    }
}

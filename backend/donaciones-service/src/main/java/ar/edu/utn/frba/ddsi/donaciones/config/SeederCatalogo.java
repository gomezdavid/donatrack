package ar.edu.utn.frba.ddsi.donaciones.config;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Atributo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.categoria.CategoriasRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.categoria.SubCategoriasRepository;
import lombok.AllArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Order(1)
@AllArgsConstructor
@ConditionalOnProperty(name = "donatrack.seed.catalogo", havingValue = "true", matchIfMissing = true)
public class SeederCatalogo implements ApplicationRunner {

    private final CategoriasRepository categoriasRepository;
    private final SubCategoriasRepository subCategoriasRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Categoria alimentos = categoria("Alimentos", Atributo.VENCIMIENTO);
        agregarSubcategorias(alimentos, List.of(
                new SubcategoriaInicial("Fideos secos", Unidad.UNIDADES),
                new SubcategoriaInicial("Arroz", Unidad.KG),
                new SubcategoriaInicial("Aceite vegetal", Unidad.LT),
                new SubcategoriaInicial("Legumbres secas", Unidad.KG)
        ));

        Categoria vestimenta = categoria("Vestimenta", Atributo.USO);
        agregarSubcategorias(vestimenta, List.of(
                new SubcategoriaInicial("Camperas de abrigo", Unidad.UNIDADES),
                new SubcategoriaInicial("Remeras", Unidad.UNIDADES),
                new SubcategoriaInicial("Pantalones", Unidad.UNIDADES),
                new SubcategoriaInicial("Ropa infantil", Unidad.UNIDADES)
        ));

        Categoria mobiliario = categoria("Mobiliario", Atributo.USO);
        agregarSubcategorias(mobiliario, List.of(
                new SubcategoriaInicial("Sillas", Unidad.UNIDADES),
                new SubcategoriaInicial("Mesas", Unidad.UNIDADES),
                new SubcategoriaInicial("Colchones", Unidad.UNIDADES)
        ));

        Categoria higiene = categoria("Higiene", Atributo.NINGUNO);
        agregarSubcategorias(higiene, List.of(
                new SubcategoriaInicial("Jabones", Unidad.UNIDADES),
                new SubcategoriaInicial("Shampoo", Unidad.ML),
                new SubcategoriaInicial("Pasta dental", Unidad.UNIDADES),
                new SubcategoriaInicial("Pañales", Unidad.UNIDADES)
        ));
    }

    private Categoria categoria(String descripcion, Atributo atributo) {
        return categoriasRepository.findAll().stream()
                .filter(c -> Boolean.TRUE.equals(c.getActivo()))
                .filter(c -> c.getDescripcion().equalsIgnoreCase(descripcion))
                .findFirst()
                .orElseGet(() -> categoriasRepository.save(Categoria.builder()
                        .descripcion(descripcion)
                        .atributo(atributo)
                        .subCategorias(List.of())
                        .build()));
    }

    private void agregarSubcategorias(Categoria categoria, List<SubcategoriaInicial> iniciales) {
        List<SubCategoria> existentes = subCategoriasRepository.findAll();
        for (SubcategoriaInicial inicial : iniciales) {
            boolean existe = existentes.stream()
                    .filter(s -> Boolean.TRUE.equals(s.getActivo()))
                    .filter(s -> s.getCategoria() != null && s.getCategoria().getId().equals(categoria.getId()))
                    .anyMatch(s -> s.getDescripcion().equalsIgnoreCase(inicial.descripcion()));

            if (!existe) {
                subCategoriasRepository.save(SubCategoria.builder()
                        .categoria(categoria)
                        .descripcion(inicial.descripcion())
                        .unidadMinima(inicial.unidad())
                        .build());
            }
        }
    }

    private record SubcategoriaInicial(String descripcion, Unidad unidad) {}
}

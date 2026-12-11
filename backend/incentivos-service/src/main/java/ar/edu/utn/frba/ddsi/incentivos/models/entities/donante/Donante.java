package ar.edu.utn.frba.ddsi.incentivos.models.entities.donante;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.DefinicionMision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.DefinicionCategoria;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Asignado;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Persistente;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.*;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "donante")
public class Donante extends Asignado {
    @Column(name = "nombre")
    private String nombre;

    @Column(name = "apellido")
    private String apellido;

    @Column(name = "contactoDefault")
    private String contactoDefault; // --> contacto ya no iba mas aca(?)

    @Column(name = "destinatario") // esto deberia ser una PK i think
    private Long   destinatarioId;

    @OneToMany(mappedBy = "donante", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SubDonacion> donaciones = new ArrayList<>();

    @Column(name = "ultimaInteraccion")
    private LocalDateTime ultimaInteraccion = LocalDateTime.now();

    @OneToMany(mappedBy = "donante", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Insignia> insignias = new ArrayList<>();

    // ordenados por id asi quedan agrupados por categoria y en el orden de las misiones
    @OneToMany(mappedBy = "donante", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ProgresoMision> progresos = new ArrayList<>();

    @Column(name = "categoriaActualidx") //Esta no se si deberia estar
    private Integer categoriaActualIdx = 0;

    // un progreso por cada mision, en orden de categoria. si ya tiene no hace nada
    public void inicializarMisiones(List<DefinicionCategoria> categorias) {
        if (!progresos.isEmpty()) return;
        for (DefinicionCategoria categoria : categorias)
            for (DefinicionMision mision : categoria.getMisiones()) {
                ProgresoMision progreso = mision.crearProgreso();
                progreso.setDonante(this);
                progresos.add(progreso);
            }
        categoriaActualIdx = 0;
    }

    public Donante(String nombre, String apellido, Long destinatarioId) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.destinatarioId = destinatarioId;
    }

    public List<ProgresoCategoria> getCategorias() {
        Map<DefinicionCategoria, List<ProgresoMision>> porCategoria = new LinkedHashMap<>();
        for (ProgresoMision p : progresos) {
            if (p.getDefinicion() == null || p.getDefinicion().getCategoria() == null) continue;
            porCategoria.computeIfAbsent(p.getDefinicion().getCategoria(), k -> new ArrayList<>()).add(p);
        }
        List<ProgresoCategoria> out = new ArrayList<>();
        for (List<ProgresoMision> l : porCategoria.values()) {
            out.add(new ProgresoCategoria(l.getFirst().getDefinicion().getCategoria(), l));
        }
        return out;
    }

    public ProgresoCategoria getCategoriaActual() {
        List<ProgresoCategoria> categorias = getCategorias();
        if (categorias.isEmpty()) return null;
        int idx = Math.min(categoriaActualIdx, categorias.size() - 1);
        return categorias.get(idx);
    }

    public String getNombreCategoria() {
        ProgresoCategoria c = getCategoriaActual();
        return c != null ? c.getNombre() : "Sin categoria";
    }

    public ProgresoMision getMisionActual() {
        ProgresoCategoria c = getCategoriaActual();
        return c != null ? c.getMisionActual() : null;
    }

    public List<ProgresoMision> misionesCompletadas() {
        List<ProgresoMision> out = new ArrayList<>();
        for (ProgresoCategoria c : getCategorias()) {
            out.addAll(c.misionesCompletadas());
        }
        return out;
    }

    public String getNombreCompleto(){
        return (nombre != null ? nombre : "") + " " + (apellido != null ? apellido : "");
    }

    // lo que se muestra en paginas publicas: nombre e inicial del apellido, no el nombre completo
    public String getNombrePublico() {
        String base = nombre != null && !nombre.isBlank() ? nombre.trim() : "Donante " + getId();
        if (apellido == null || apellido.isBlank() || "-".equals(apellido.trim())) return base;
        return base + " " + Character.toUpperCase(apellido.trim().charAt(0)) + ".";
    }

    public Optional<Insignia> getInsignia(Long insigniaId) {
        return insignias.stream().filter(i -> i.getId() != null && i.getId().equals(insigniaId)).findFirst();
    }

    // las insignias viejas no guardaban la categoria: se saca de la mision con el mismo nombre
    public String categoriaDe(Insignia insignia) {
        if (insignia.getCategoria() != null) return insignia.getCategoria();
        return progresos.stream()
                .map(ProgresoMision::getDefinicion)
                .filter(d -> d != null && d.getCategoria() != null && d.getNombre() != null
                        && d.getNombre().equals(insignia.getNombre()))
                .map(d -> d.getCategoria().getNombre())
                .findFirst()
                .orElse(null);
    }
}
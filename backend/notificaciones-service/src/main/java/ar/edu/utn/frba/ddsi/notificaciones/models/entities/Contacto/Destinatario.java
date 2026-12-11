package ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto;

import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.notificaciones.models.Asignado;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "destinatario")
public class Destinatario extends Asignado {

    // un contacto por medio: el medio funciona como clave para editar, borrar y
    // elegir el predeterminado. orphanRemoval para que al sacarlo de la lista se borre
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "destinatario_id", referencedColumnName = "id")
    private List<Contacto> contactos;

    // apunta a uno de la lista, no a una copia aparte: si fuera una copia, al
    // editar o borrar el contacto el predeterminado quedaba con el dato viejo
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "destinatario_id", referencedColumnName = "id")
    private Contacto contactoPredeterminado;

    public Destinatario(List<Contacto> contactos, MedioNotificacion medioPredeterminado) {
        this.contactos = new ArrayList<>();
        contactos.forEach(this::agregarContacto);
        this.contactoPredeterminado = buscar(medioPredeterminado);
        if (this.contactoPredeterminado == null && !this.contactos.isEmpty())
            this.contactoPredeterminado = this.contactos.getFirst();
    }

    public void agregarContacto(Contacto contacto) {
        if (buscar(contacto.getMedioNotificacion()) != null)
            throw new BusinessException("Ya tenés un contacto por " + contacto.getMedioNotificacion()
                    + ". Si cambió, editalo en vez de agregar otro.");
        contactos.add(contacto);
        if (contactoPredeterminado == null) contactoPredeterminado = contacto;
    }

    // se cambia el dato del mismo contacto, asi el predeterminado sigue apuntando bien
    public void updateContacto(Contacto contacto) {
        acomodarPredeterminado();
        Contacto existente = buscar(contacto.getMedioNotificacion());
        if (existente == null) throw new BusinessException("No existe el contacto");
        existente.setIdentificador(contacto.getIdentificador());
    }

    public void eliminarContacto(MedioNotificacion tipoContacto) {
        acomodarPredeterminado();
        Contacto aBorrar = buscar(tipoContacto);
        if (aBorrar == null) throw new ResourceNotFoundException("Contacto no encontrado");
        if (contactos.size() == 1) throw new BusinessException("Un destinatario no puede no tener contactos");
        // el mail es obligatorio: se puede cambiar pero no sacar
        if (tipoContacto == MedioNotificacion.EMAIL)
            throw new BusinessException("El mail es obligatorio. Podés cambiarlo, pero no borrarlo.");

        contactos.remove(aBorrar);
        if (contactoPredeterminado == aBorrar) {
            // si borran el predeterminado pasamos al mail, o al que quede
            contactoPredeterminado = contactos.stream()
                    .min(Comparator.comparing(c -> c.getMedioNotificacion() == MedioNotificacion.EMAIL ? 0 : 1))
                    .orElse(null);
        }
    }

    public void setContactoPredeterminado(MedioNotificacion medioNotificacion) {
        acomodarPredeterminado();
        Contacto contacto = buscar(medioNotificacion);
        if (contacto == null) throw new ResourceNotFoundException("Contacto no encontrado");
        contactoPredeterminado = contacto;
    }

    public MedioNotificacion getMedioNotificacionPredeterminado() {
        acomodarPredeterminado();
        return contactoPredeterminado.getMedioNotificacion();
    }

    // los destinatarios creados antes tienen el predeterminado como copia suelta:
    // lo volvemos a apuntar al de la lista con el mismo medio
    public void acomodarPredeterminado() {
        if (contactos == null || contactos.isEmpty()) return;
        if (contactoPredeterminado != null && contactos.contains(contactoPredeterminado)) return;
        Contacto mismoMedio = contactoPredeterminado == null ? null : buscar(contactoPredeterminado.getMedioNotificacion());
        contactoPredeterminado = mismoMedio != null ? mismoMedio : contactos.getFirst();
    }

    private Contacto buscar(MedioNotificacion medio) {
        if (contactos == null || medio == null) return null;
        return contactos.stream().filter(c -> c.mismoMedio(medio)).findFirst().orElse(null);
    }
}

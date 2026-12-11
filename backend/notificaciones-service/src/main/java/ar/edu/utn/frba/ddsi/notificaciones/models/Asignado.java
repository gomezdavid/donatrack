package ar.edu.utn.frba.ddsi.notificaciones.models;


import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@MappedSuperclass
public abstract class Asignado extends Persistente {
  @Id
  private Long id;
}

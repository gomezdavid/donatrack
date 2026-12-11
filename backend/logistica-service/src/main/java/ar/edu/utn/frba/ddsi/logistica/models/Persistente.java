package ar.edu.utn.frba.ddsi.logistica.models;

import dev.morphia.annotations.Property;
import dev.morphia.annotations.Id;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;


@Getter
@Setter
@SuperBuilder
public abstract class Persistente {
  @Id
  private Long id;

  @Property
  private LocalDateTime fechaAlta;

  @Property
  private LocalDateTime fechaModificacion;

  public Persistente() {
    this.fechaAlta = LocalDateTime.now();
  }
}
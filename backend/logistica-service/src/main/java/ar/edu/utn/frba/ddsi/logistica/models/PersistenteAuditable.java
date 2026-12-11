package ar.edu.utn.frba.ddsi.logistica.models;

import dev.morphia.annotations.Property;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
public abstract class PersistenteAuditable extends Persistente {

  @Property
  private String nombreDeUsuario;

  protected PersistenteAuditable() {
  }
}
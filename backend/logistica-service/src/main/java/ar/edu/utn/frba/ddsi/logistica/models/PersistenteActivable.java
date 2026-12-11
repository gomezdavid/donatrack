package ar.edu.utn.frba.ddsi.logistica.models;

import dev.morphia.annotations.Property;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
public abstract class PersistenteActivable extends Persistente {

  @Property
  @Builder.Default
  private Boolean activo = true;

  protected PersistenteActivable() {
    this.activo = true;
  }
}
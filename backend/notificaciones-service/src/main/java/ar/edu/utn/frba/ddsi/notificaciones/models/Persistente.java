package ar.edu.utn.frba.ddsi.notificaciones.models;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@MappedSuperclass
public abstract class Persistente {
  @Column
  // Boolean se transforma en tiny int en MySQL
  private Boolean activo;

  @Column
  // Se transforma a datetime
  private LocalDateTime fechaAlta;

  @Column
  private LocalDate fechaModificacion;

  @Column
  private String nombreDeUsuario;

  public Persistente() {
    this.fechaAlta = LocalDateTime.now();
    this.activo = true;
  }
}

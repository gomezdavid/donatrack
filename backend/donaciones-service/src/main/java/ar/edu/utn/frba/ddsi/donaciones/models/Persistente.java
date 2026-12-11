package ar.edu.utn.frba.ddsi.donaciones.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@MappedSuperclass
public abstract class Persistente {
  @Column(name = "activo")
  private Boolean activo = true;
  // Boolean se transforma en tiny int en MySQL

  @Column(name = "fecha_alta")
  private LocalDateTime fechaAlta = LocalDateTime.now();
  @Column(name = "fecha_modificacion")
  private LocalDateTime fechaModificacion;
  @Column(name = "fecha_baja")
  private LocalDateTime fechaBaja;

  // Se transforman a datetime

  @Column(name = "ususario_modificacion")
  private String usuarioModificacion;
  @Column(name = "ususario_alta")
  private String usuarioAlta;
  @Column(name = "ususario_baja")
  private String usuarioBaja;
}

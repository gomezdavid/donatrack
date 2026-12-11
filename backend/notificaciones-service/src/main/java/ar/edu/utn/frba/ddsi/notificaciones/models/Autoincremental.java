package ar.edu.utn.frba.ddsi.notificaciones.models;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@MappedSuperclass
public abstract class Autoincremental extends Persistente {
  @Id
  // Esto funciona como PK
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  // es el autoincremental, también existe el uuid
  private Long id;
}

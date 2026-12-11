package ar.edu.utn.frba.ddsi.incentivos.models.entities;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@MappedSuperclass
public abstract class Autoincremental extends Persistente{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

}

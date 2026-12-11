package ar.edu.utn.frba.ddsi.commons;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public class PageableValidator {
  public static Pageable validar(Pageable pageable) {
    return PageRequest.of(
        pageable.getPageNumber(),
        Math.clamp(pageable.getPageSize(), 0, 50),
        pageable.getSort()
    );
  }
}
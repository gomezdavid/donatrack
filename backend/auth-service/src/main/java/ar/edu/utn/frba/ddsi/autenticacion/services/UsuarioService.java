package ar.edu.utn.frba.ddsi.autenticacion.services;

import ar.edu.utn.frba.ddsi.autenticacion.dto.Pagina;
import ar.edu.utn.frba.ddsi.autenticacion.dto.filtro.UsuarioFiltro;
import ar.edu.utn.frba.ddsi.autenticacion.dto.usuario.*;
import org.springframework.data.domain.Pageable;

public interface UsuarioService {

    Pagina<UsuarioResponse> findAll(UsuarioFiltro filtro, Pageable pageable);

    UsuarioResponse findById(Long id);

    UsuarioResponse create(UsuarioRequest request);

    UsuarioResponse update(Long id, UsuarioRequest request);

    void updatePermisos(Long id, PermisoRequest request);

    void delete(Long id);

    void cambiarContrasena(Long id, ContrasenaRequest request);
}

package ar.edu.utn.frba.ddsi.autenticacion.services.impl;

import ar.edu.utn.frba.ddsi.autenticacion.dto.Pagina;
import ar.edu.utn.frba.ddsi.autenticacion.dto.filtro.UsuarioFiltro;
import ar.edu.utn.frba.ddsi.autenticacion.dto.usuario.*;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.mapper.PaginaMapper;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.mapper.UsuarioMapper;
import ar.edu.utn.frba.ddsi.autenticacion.models.repositories.UsuarioSpecification;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.commons.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.ContrasenaHandler;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.repositories.UsuariosRepository;
import ar.edu.utn.frba.ddsi.autenticacion.services.UsuarioService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@AllArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {
    private final UsuariosRepository repository;
    private final ContrasenaHandler contrasenas;

    @Override
    public Pagina<UsuarioResponse> findAll(
            UsuarioFiltro filtro,
            Pageable pageable
    ) {
        return PaginaMapper.toResponse(
                repository.findAll(UsuarioSpecification.from(filtro), pageable),
                UsuarioMapper::toResponse
        );
    }

    @Override
    public UsuarioResponse findById(Long id) {
        return UsuarioMapper.toResponse(getUsuario(id));
    }

    @Override
    public UsuarioResponse create(UsuarioRequest request) {
        Usuario usuario = UsuarioMapper.toEntity(request);
        usuario.setContrasena(contrasenas.hashear(request.contrasena()));

        // TODO actualizar
        if(repository.existsByUsernameAndActivoTrue(usuario.getUsername()))
            throw new BusinessException("El usuario ya existe");

        repository.save(usuario);
        return UsuarioMapper.toResponse(usuario);
    }

    @Override
    public UsuarioResponse update(Long id, UsuarioRequest request) {
        Usuario usuario = getUsuario(id);

        if(!usuario.getUsername().equals(request.username()) && repository.existsByUsernameAndActivoTrue(request.username()))
            throw new BusinessException("El nombre de usuario ya existe");

        usuario.setUsername(request.username());
        usuario.setContrasena(contrasenas.hashear(request.contrasena()));

        repository.save(usuario);
        return UsuarioMapper.toResponse(usuario);
    }

    @Override
    public void updatePermisos(Long id, PermisoRequest request) {
        Usuario usuario = getUsuario(id);

        usuario.setFechaModificacion(LocalDateTime.now());
        usuario.getPermisos().clear();
        usuario.getPermisos().addAll(request.permisos());

        repository.save(usuario);
    }

    @Override
    public void delete(Long id) {
        Usuario usuario = getUsuario(id);

        usuario.setFechaBaja(LocalDateTime.now());
        usuario.setActivo(false);

        repository.save(usuario);
    }

    private Usuario getUsuario(Long id){
        return repository
            .findByIdAndActivoTrue(id)
            .orElseThrow(()->new ResourceNotFoundException("el usuario no existe"));
    }

    @Override
    public void cambiarContrasena(Long id, ContrasenaRequest request) {
        Usuario usuario = getUsuario(id);
        if (!contrasenas.verificar(request.actual(), usuario))
            throw new BusinessException("La contraseña actual no es correcta");
        usuario.setContrasena(contrasenas.hashear(request.nueva()));
        repository.save(usuario);
    }
}

package ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.handler;

import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteRequestUpdate;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.DireccionMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.DonanteMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.GobArApiCaller;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class HumanoHandler implements DonanteHandler{

    @Override
    public TipoDonante getTipo() {
        return TipoDonante.HUMANO;
    }

    @Override
    public Donante crear(DonanteRequestCreate req, Usuario usuario, DireccionDTO direccion) {
        return Donante
                .builder()
                .usuario(usuario)
                .nombre(req.nombre())
                .apellido(req.apellido())
                .fechaNacimiento(req.fechaNacimiento())
                .genero(req.genero())
                .direccion(DireccionMapper.toEntity(direccion))
                .tipoDonante(req.tipoDonante())
                .documento(req.documento())
                .ultimaDonacionRealizada(LocalDate.now())
                .mail(req.mail())
                .build();
    }

    @Override
    public void actualizar(Donante donante, DonanteRequestUpdate req) {
        if (req.razonSocial() != null || req.tipoOrganizacion() != null || req.rubro() != null)
            throw new BusinessException("Se esta intentando actualizar un campo no perteneciente a un donante humano");

        if (req.nombre() == null || req.nombre().isEmpty())
            throw new BadRequestException("el nombre es obligatorio");
        if (req.apellido() == null || req.apellido().isEmpty())
            throw new BadRequestException("el apellido es obligatorio");
        if (req.genero() == null || req.genero().isEmpty())
            throw new BadRequestException("el género es obligatorio");

        donante.setNombre(req.nombre());
        donante.setApellido(req.apellido());
        donante.setGenero(req.genero());
    }

    @Override
    public DonanteResponse toResponse(Donante donante) {
        return DonanteMapper.toResponse(donante);
    }
}

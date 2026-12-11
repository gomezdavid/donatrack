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
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;

@Component
public class JuridicoHandler implements DonanteHandler{

    @Override
    public TipoDonante getTipo() {
        return TipoDonante.JURIDICO;
    }

    @Override
    public Donante crear(DonanteRequestCreate req, Usuario usuario, DireccionDTO direccion) {
        return Donante
                .builder()
                .usuario(usuario)
                .razonSocial(req.razonSocial())
                .tipoOrganizacion(req.tipoOrganizacion())
                .rubro(req.rubro())
                .representantes(new ArrayList<>())
                .direccion(DireccionMapper.toEntity(direccion))
                .tipoDonante(req.tipoDonante())
                .documento(req.documento())
                .ultimaDonacionRealizada(LocalDate.now())
                .mail(req.mail())
                .build();
    }

    @Override
    public void actualizar(Donante donante, DonanteRequestUpdate req) {
        if (req.nombre() != null || req.apellido() != null || req.genero() != null)
            throw new BusinessException("Se esta intentando actualizar un campo no perteneciente a un donanteId juridico");

        if (req.razonSocial() == null || req.razonSocial().isEmpty())
            throw new BadRequestException("la razón social es obligatoria");
        if (req.tipoOrganizacion() == null)
            throw new BadRequestException("el tipo de organización es obligatorio");
        if (req.rubro() == null)
            throw new BadRequestException("el rubro es obligatorio");

        donante.setRazonSocial(req.razonSocial());
        donante.setTipoOrganizacion(req.tipoOrganizacion());
        donante.setRubro(req.rubro());
    }

    @Override
    public DonanteResponse toResponse(Donante donante) {
        return DonanteMapper.toResponse(donante, donante.getRepresentantes());
    }
}

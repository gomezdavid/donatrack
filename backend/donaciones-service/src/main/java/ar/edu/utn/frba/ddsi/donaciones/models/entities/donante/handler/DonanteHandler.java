package ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.handler;

import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteRequestUpdate;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;

public interface DonanteHandler {
    TipoDonante getTipo();
    Donante crear(DonanteRequestCreate req, Usuario usuario, DireccionDTO direccion);
    void actualizar(Donante donante, DonanteRequestUpdate req);
    DonanteResponse toResponse(Donante donante);
}

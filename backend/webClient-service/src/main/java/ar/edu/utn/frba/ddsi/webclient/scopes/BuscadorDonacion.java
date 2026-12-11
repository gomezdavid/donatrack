package ar.edu.utn.frba.ddsi.webclient.scopes;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario.BenDonacionesReq;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PagNomQuery;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario.BenDonacionesRes;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PickerDTO;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

@Component
@SessionScope
@Getter
@Setter
@NoArgsConstructor
public class BuscadorDonacion {
	Long        subId = null;
	PagNomQuery query = new PagNomQuery(1, "");

	Long   necId   = null;
	String donante = null;
	String estado  = null;

	public BenDonacionesRes toFiltroModel() {
		return new BenDonacionesRes(necId, donante, estado, query);
	}

	public void setQuery(int pag, String nom) {
		query = new PagNomQuery(pag, nom);
	}

	public void actualizar(BenDonacionesReq req) {
		necId   = req.necesidadId();
		donante = req.donante();
		estado  = req.estado();
		if(req.pedido() != null)
			actualizar(req.pedido());
	}


	private void actualizar(PickerDTO pedido) {
		if(pedido.id() != null){
			subId = pedido.id() < 0 ? null : pedido.id();
			setQuery(1, "");
		} else if(pedido.pag() != null)
			setQuery(pedido.pag(), pedido.nombre());
		else
			setQuery(query.pagina(), pedido.nombre());
	}

	public void limpiar() {
		subId   = null;
		necId   = null;
		donante = null;
		estado  = null;

		query = new PagNomQuery(1, "");
	}
}

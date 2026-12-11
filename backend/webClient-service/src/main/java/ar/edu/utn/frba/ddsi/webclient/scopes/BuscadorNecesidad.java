package ar.edu.utn.frba.ddsi.webclient.scopes;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario.BenNecesidadesReq;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario.BenNecesidadesRes;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PagNomQuery;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PickerDTO;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.time.LocalDate;

@Component
@SessionScope
@Getter
@Setter
@NoArgsConstructor
public class BuscadorNecesidad {
	Long subId = null;
	PagNomQuery query = new PagNomQuery(1, "");

	String    descripcion = null;
	String    estado      = null;
	String    tipo        = null;
	LocalDate fechaInicio = null;

	public BenNecesidadesRes toFiltroModel() {
		return new BenNecesidadesRes(query, descripcion, estado, tipo, fechaInicio);
	}

	public void actualizar(BenNecesidadesReq req) {
		this.descripcion = req.descripcion();
		this.estado      = nullSiVacio(req.estado());
		this.tipo        = nullSiVacio(req.tipo());
		this.fechaInicio = req.fechaInicio();

		if(req.pedido() != null)
			actualizar(req.pedido());
	}

	private void setQuery(int num, String nombre){
		query = new PagNomQuery(num, nombre);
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
		subId       = null;
		descripcion = null;
		estado      = null;
		tipo        = null;
		fechaInicio = null;

		query = new PagNomQuery(1, "");
	}

	private String nullSiVacio(String texto) {
		if(texto == null) return null;
		if(texto.isBlank()) return null;
		return texto;
	}
}

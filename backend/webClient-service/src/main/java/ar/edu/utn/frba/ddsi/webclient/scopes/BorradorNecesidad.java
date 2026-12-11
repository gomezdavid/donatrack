package ar.edu.utn.frba.ddsi.webclient.scopes;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario.*;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PagNomQuery;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PickerDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;
import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Component
@SessionScope
@Getter
@Setter
public class BorradorNecesidad {
	private Long pedId = null;
	private Long catId = null;

	private PagNomQuery catQuery = new PagNomQuery(1, "");
	private PagNomQuery pedQuery = new PagNomQuery(1, "");

	private String descripcion  = "";
	private String tipo         = null;
	private Long   cantidadDias = null;
	private Double cantidad     = null;

	private List<PedidoDTO> pedidos = new ArrayList<>();

	public BenNuevaNecRes get() {
		return new BenNuevaNecRes(descripcion, tipo, cantidadDias, cantidad, catQuery, pedQuery, pedidos);
	}

	public void actualizar(BenNuevaNecReq req) {
		descripcion  = req.descripcion();
		tipo         = req.tipo();
		cantidadDias = req.cantidadDias();
		cantidad     = req.cantidad();

		if(req.pedido() != null) {
			pedQuery = actualizarQuery(req.pedido(), pedQuery);
			if(req.pedido().id() != null)
				pedId = req.pedido().id() < 0 ? null : req.pedido().id();
		}

		if(req.categoria() != null) {
			catQuery = actualizarQuery(req.categoria(), catQuery);
			if(req.categoria().id() != null)
				catId = req.categoria().id() < 0 ? null : req.categoria().id();
		}
	}

	private PagNomQuery actualizarQuery(PickerDTO pedido, PagNomQuery vieja) {
		if(pedido.id() != null)
			return new PagNomQuery(1, "");
		if(pedido.pag() != null)
			return new PagNomQuery(pedido.pag(), pedido.nombre());
		return new PagNomQuery(vieja.pagina(), pedido.nombre());
	}

	public void agregarPedido(SubCategoriaResponse res) {
		if(cantidad == null) return;
		pedidos.add(new PedidoDTO(pedId, cantidad, res.nombre() + " (" + res.unidad() + ")"));
		limpiar();
	}

	public void eliminarPedido(Long id) {
		pedidos = pedidos.stream().filter(p -> !Objects.equals(p.id(), id)).toList();
		limpiar();
	}

	public void limpiar() {
		pedId = null;
		catId = null;
		catQuery = new PagNomQuery(1, "");
		pedQuery = new PagNomQuery(1, "");
		cantidad = null;
	}

	public void limpiarTodo() {
		pedId = null;
		catId = null;

		catQuery = new PagNomQuery(1, "");
		pedQuery = new PagNomQuery(1, "");

		descripcion  = "";
		tipo         = null;
		cantidadDias = null;
		cantidad     = null;
		pedidos.clear();
	}
}
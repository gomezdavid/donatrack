package ar.edu.utn.frba.ddsi.autenticacion.domain;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Contacto;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.TipoContacto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

public class BeneficiarioTest {

    @BeforeEach
    void SetUp(){}

    @Test
    void crearBeneficiarioNew(){
        Beneficiario beneficiario = new Beneficiario(
                TipoEntidad.COMEDOR,
                new Direccion("direccion", null, null),
                "comedor N°47",
                null,
                null,
                0L,
                0L,
                new ArrayList<>()
        );

        assertNull(beneficiario.getId());
        assertEquals(TipoEntidad.COMEDOR, beneficiario.getTipoEntidad());
        assertEquals("direccion", beneficiario.getDireccion().getDireccion());
        assertEquals("comedor N°47", beneficiario.getRazonSocial());
        assertNull(beneficiario.getUltimaDonacionRecibida());
    }

    @Test
    void crearBeneficiarioBuild(){
        Contacto telefono = new Contacto(TipoContacto.SMS, "+54123846872");

        Beneficiario beneficiario = Beneficiario.builder()
                .tipoEntidad(TipoEntidad.COMEDOR)
                .direccion(new Direccion("direccion", null, null))
                .razonSocial("comedor N°47")
                .build();

        assertNull(beneficiario.getId());
        assertEquals(TipoEntidad.COMEDOR, beneficiario.getTipoEntidad());
        assertEquals("direccion", beneficiario.getDireccion().getDireccion());
        assertEquals("comedor N°47", beneficiario.getRazonSocial());
        assertNull(beneficiario.getUltimaDonacionRecibida());
    }
}

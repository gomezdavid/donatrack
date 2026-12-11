package ar.edu.utn.frba.ddsi.autenticacion.dto.google;

import ar.edu.utn.frba.ddsi.autenticacion.dto.auth.AuthDTO;

// si el mail de google ya es de un donante o una entidad vuelve la sesion como en el login
// comun. si no, vuelven los datos de google para que el cliente web arme el registro
// (el codigo de google se puede usar una sola vez, asi que no se puede volver a pedir)
public record GoogleLoginDTO(
    Boolean registrado,
    AuthDTO sesion,
    String  mail,
    String  nombre,
    String  apellido
) {
    public static GoogleLoginDTO conSesion(AuthDTO sesion, CuentaGoogle cuenta) {
        return new GoogleLoginDTO(true, sesion, cuenta.email(), cuenta.nombre(), cuenta.apellido());
    }

    public static GoogleLoginDTO sinCuenta(CuentaGoogle cuenta) {
        return new GoogleLoginDTO(false, null, cuenta.email(), cuenta.nombre(), cuenta.apellido());
    }
}

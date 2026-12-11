package ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario;

// mismas reglas de formato que usa notificaciones para sus contactos. si donaciones
// deja pasar algo que notificaciones despues rechaza, el destinatario nunca se crea
public class Contactos {
    private Contactos() {}

    public static boolean mailValido(String mail) {
        return mail != null && mail.trim().matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z0-9.-]+$");
    }

    public static boolean telefonoValido(String telefono) {
        return telefono != null && normalizarTelefono(telefono).matches("^\\+[0-9]{8,15}$");
    }

    // "+54 9 11 4000-1111" -> "+5491140001111"
    public static String normalizarTelefono(String telefono) {
        return telefono == null ? null : telefono.trim().replaceAll("[\\s\\-()]", "");
    }
}

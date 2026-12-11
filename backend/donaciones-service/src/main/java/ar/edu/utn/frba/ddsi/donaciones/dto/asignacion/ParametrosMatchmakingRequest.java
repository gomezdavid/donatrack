package ar.edu.utn.frba.ddsi.donaciones.dto.asignacion;

// a1, a2 y a3 tienen que sumar 1; factorSuavizado es el alfa de prioridad a sub-atendidos
public record ParametrosMatchmakingRequest(
        Double pesoTextual,
        Double pesoVolumen,
        Double pesoTipo,
        Double factorSuavizado
) {}

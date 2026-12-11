package ar.edu.utn.frba.ddsi.autenticacion.dto;


import java.util.List;
import java.util.function.Function;

public record Pagina<T> (
    List<T> elementos,
    int numeroPag,
    int tamanoPag,
    int totalPag
) {}

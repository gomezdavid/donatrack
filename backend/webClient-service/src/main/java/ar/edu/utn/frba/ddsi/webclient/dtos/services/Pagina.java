package ar.edu.utn.frba.ddsi.webclient.dtos.services;


import java.util.List;

public record Pagina<T> (
    List<T> elementos,
    int numeroPag,
    int tamanoPag,
    int totalPag
) {}

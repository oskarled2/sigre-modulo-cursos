package com.ecm.sigre.registro.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/** Pagina de resultados. {@code pagina} empieza en 0. */
public record PaginaResponse<T>(List<T> elementos, int pagina, int totalPaginas, long total) {

    public static <T> PaginaResponse<T> desde(Page<T> p) {
        return new PaginaResponse<>(p.getContent(), p.getNumber(), p.getTotalPages(), p.getTotalElements());
    }
}

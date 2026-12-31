package com.ecm.sigre.preinscripcion.dto;

import com.ecm.sigre.cursos.model.CursoEvento;

import java.time.LocalDateTime;

/** Lo que ve de un curso quien todavia no tiene cuenta. */
public record CursoAbiertoResponse(Long id, String nombreCurso, Integer duracionHoras, LocalDateTime fechaInicio,
                                   LocalDateTime fechaFin, String lugar, boolean conCupo) {

    public static CursoAbiertoResponse desde(CursoEvento c, boolean conCupo) {
        return new CursoAbiertoResponse(c.getId(), c.getNombre(), c.getDuracionHoras(), c.getFechaInicio(),
                c.getFechaFin(), c.getLugar(), conCupo);
    }
}

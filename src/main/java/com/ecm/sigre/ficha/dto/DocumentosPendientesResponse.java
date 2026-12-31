package com.ecm.sigre.ficha.dto;

import com.ecm.sigre.cursos.dto.InscripcionResponse;

import java.time.LocalDateTime;

/** Inscripcion con documentos por revisar; {@code desde} es la carga mas antigua. */
public record DocumentosPendientesResponse(InscripcionResponse inscripcion, long pendientes, LocalDateTime desde) {
}

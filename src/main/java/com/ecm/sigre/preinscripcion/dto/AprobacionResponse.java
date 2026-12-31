package com.ecm.sigre.preinscripcion.dto;

import com.ecm.sigre.usuarios.dto.ClaveTemporalResponse;

/** {@code cuentaNueva} trae la clave temporal, que solo se muestra esta vez; null si la persona ya tenia cuenta. */
public record AprobacionResponse(Long idInscripcion, ClaveTemporalResponse cuentaNueva) {
}

package com.ecm.sigre.preinscripcion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Motivo del rechazo, solo para el personal. */
public record RechazoRequest(
        @NotBlank(message = "Escribe el motivo") @Size(max = 300, message = "El motivo admite 300 caracteres")
        String motivo) {
}

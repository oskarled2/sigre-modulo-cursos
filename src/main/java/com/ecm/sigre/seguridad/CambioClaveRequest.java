package com.ecm.sigre.seguridad;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cambio de la clave propia. */
public record CambioClaveRequest(
        @NotBlank(message = "La clave actual es obligatoria") @Size(max = 72) String actual,
        @NotBlank(message = "La clave nueva es obligatoria")
        @Size(min = 10, max = 72, message = "La clave nueva debe tener entre 10 y 72 caracteres") String nueva) {

    /** Evita que las claves aparezcan en los registros. */
    @Override
    public String toString() {
        return "CambioClaveRequest[claves ocultas]";
    }
}

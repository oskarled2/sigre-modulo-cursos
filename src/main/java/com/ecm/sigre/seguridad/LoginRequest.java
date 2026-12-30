package com.ecm.sigre.seguridad;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Credenciales. BCrypt solo usa los primeros 72 bytes de la clave. */
public record LoginRequest(
        @NotBlank(message = "El correo es obligatorio") @Size(max = 100) String correo,
        @NotBlank(message = "La clave es obligatoria") @Size(max = 72) String clave) {

    /** Evita que la clave aparezca en los registros. */
    @Override
    public String toString() {
        return "LoginRequest[clave oculta]";
    }
}

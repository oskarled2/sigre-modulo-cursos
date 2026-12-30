package com.ecm.sigre.registro.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Consulta publica: pide numero y documento para que nadie pueda recorrer el registro de E.C.M. */
public record VerificacionRegistroRequest(
        @NotBlank(message = "El numero de registro es obligatorio")
        @Pattern(regexp = "(?i)\\s*(ECM)?\\s*\\d{1,9}\\s*", message = "El numero tiene la forma ECM34728")
        String numeroRegistro,
        @NotBlank(message = "El documento es obligatorio") String numeroDocumento) {
}

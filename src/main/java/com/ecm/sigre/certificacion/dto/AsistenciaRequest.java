package com.ecm.sigre.certificacion.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Codigo QR leido por el instructor.
 *
 * @param codigoQr texto del QR (SIGRE-INS-{idInscripcion}-{idUsuario})
 */
public record AsistenciaRequest(@NotBlank(message = "El codigo QR es obligatorio") String codigoQr) {
}

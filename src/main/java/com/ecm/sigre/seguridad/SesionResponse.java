package com.ecm.sigre.seguridad;

import java.time.Instant;

/**
 * Sesion iniciada. El token se envia en la cabecera {@code Authorization: Bearer}.
 *
 * @param idInstructor registro de instructor de la cuenta, o null si no lo es
 */
public record SesionResponse(String token, Instant vence, Long idUsuario, String nombre, String correo, String rol,
                             Long idInstructor) {
}

package com.ecm.sigre.seguridad;

import java.time.Instant;

/** Sesion iniciada. El token se envia en la cabecera {@code Authorization: Bearer}. */
public record SesionResponse(String token, Instant vence, Long idUsuario, String nombre, String correo, String rol) {
}

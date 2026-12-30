package com.ecm.sigre.usuarios.dto;

import jakarta.validation.constraints.NotNull;

/** Activa o desactiva una cuenta. */
public record EstadoCuentaRequest(@NotNull(message = "Indica si la cuenta queda activa") Boolean activo) {
}

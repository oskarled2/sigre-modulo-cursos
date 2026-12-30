package com.ecm.sigre.registro.dto;

import com.ecm.sigre.registro.model.EstadoCertificacion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Decision sobre una certificacion dudosa; el motivo queda guardado. */
public record RevisionRequest(
        @NotNull(message = "El estado es obligatorio") EstadoCertificacion estado,
        @NotBlank(message = "Escribe el motivo") @Size(max = 300) String observacion) {
}

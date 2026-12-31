package com.ecm.sigre.ficha.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** {@code idDocumento} es el archivo que se vio: si el participante lo cambio, la revision no se aplica al nuevo. */
public record RevisionDocumentoRequest(
        @NotNull(message = "Falta el documento") Long idDocumento,
        @NotNull(message = "Indica si se aprueba") Boolean aprobado,
        @Size(max = 300, message = "El motivo admite 300 caracteres") String motivo) {

    @AssertTrue(message = "Escribe que debe corregir el participante")
    public boolean isMotivoCompleto() {
        return !Boolean.FALSE.equals(aprobado) || motivo != null && !motivo.isBlank();
    }
}

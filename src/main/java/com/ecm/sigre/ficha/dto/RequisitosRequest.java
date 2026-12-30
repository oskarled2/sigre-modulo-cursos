package com.ecm.sigre.ficha.dto;

import com.ecm.sigre.ficha.model.RequisitoInscripcion;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

/** Documentos que ya recibio el personal de E.C.M. */
public record RequisitosRequest(
        @NotNull(message = "Envia la lista de requisitos entregados") Set<RequisitoInscripcion> entregados) {
}

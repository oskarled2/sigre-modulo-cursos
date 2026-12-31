package com.ecm.sigre.ficha.dto;

import jakarta.validation.constraints.NotNull;

/** Declaracion de consumo en las ultimas 24 horas. */
public record ConsumoRequest(
        @NotNull(message = "Indica si consumio alcohol") Boolean alcohol,
        @NotNull(message = "Indica si consumio sustancias psicoactivas") Boolean sustancias) {

    /** Evita que los datos de salud lleguen a los registros del servidor. */
    @Override
    public String toString() {
        return "ConsumoRequest[datos ocultos]";
    }
}

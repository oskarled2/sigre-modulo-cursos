package com.ecm.sigre.certificacion.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Notas que registra el instructor.
 *
 * @param notaTeorica  nota teorica entre 0 y 10
 * @param notaPractica nota practica entre 0 y 10
 */
public record EvaluacionRequest(
        @NotNull(message = "La nota teorica es obligatoria")
        @DecimalMin(value = "0", message = "La nota teorica debe estar entre 0 y 10")
        @DecimalMax(value = "10", message = "La nota teorica debe estar entre 0 y 10")
        BigDecimal notaTeorica,

        @NotNull(message = "La nota practica es obligatoria")
        @DecimalMin(value = "0", message = "La nota practica debe estar entre 0 y 10")
        @DecimalMax(value = "10", message = "La nota practica debe estar entre 0 y 10")
        BigDecimal notaPractica
) {
}

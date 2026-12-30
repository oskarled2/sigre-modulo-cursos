package com.ecm.sigre.usuarios.dto;

import com.ecm.sigre.usuarios.model.AfiliacionArl;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Afiliacion a ARL de un participante. Los cursos de alturas exigen nivel V (RF-01). */
public record ArlDatos(
        @NotBlank(message = "El nombre de la ARL es obligatorio") @Size(max = 100) String nombre,
        @NotNull(message = "El nivel de riesgo es obligatorio")
        @Pattern(regexp = "I|II|III|IV|V", message = "El nivel de riesgo va de I a V") String nivelRiesgo,
        @NotNull(message = "El inicio de la cobertura es obligatorio") LocalDate inicio,
        @NotNull(message = "El fin de la cobertura es obligatorio") LocalDate fin) {

    public static ArlDatos desde(AfiliacionArl a) {
        return new ArlDatos(a.getNombreArl(), a.getNivelRiesgo(), a.getFechaInicioCobertura(),
                a.getFechaFinCobertura());
    }
}

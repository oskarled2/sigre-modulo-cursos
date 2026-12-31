package com.ecm.sigre.usuarios.dto;

import com.ecm.sigre.usuarios.model.Instructor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Licencia SST de un instructor. */
public record LicenciaDatos(
        @NotBlank(message = "La especialidad es obligatoria") @Size(max = 100) String especialidad,
        @NotBlank(message = "El numero de licencia es obligatorio") @Size(max = 50) String numero,
        @NotNull(message = "El vencimiento de la licencia es obligatorio") LocalDate vencimiento) {

    public static LicenciaDatos desde(Instructor i) {
        return new LicenciaDatos(i.getEspecialidad(), i.getNumeroLicencia(), i.getFechaVencimientoLicencia());
    }
}

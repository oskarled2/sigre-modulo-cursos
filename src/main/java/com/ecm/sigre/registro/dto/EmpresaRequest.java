package com.ecm.sigre.registro.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos legales de una empresa. */
public record EmpresaRequest(
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 200) String nombre,
        @Pattern(regexp = "\\d{6,12}(-\\d)?", message = "Escribe el NIT solo con numeros, por ejemplo 901797281-1")
        String nit,
        @Size(max = 150) String representanteLegal) {
}

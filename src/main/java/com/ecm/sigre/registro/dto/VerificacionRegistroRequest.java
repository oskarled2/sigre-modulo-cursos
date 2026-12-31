package com.ecm.sigre.registro.dto;

import com.ecm.sigre.registro.model.ProgramaFormacion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Consulta publica: pide numero y documento para que nadie pueda recorrer el registro de E.C.M. */
public record VerificacionRegistroRequest(
        @NotBlank(message = "El numero de registro es obligatorio")
        @Pattern(regexp = "(?i)\\s*(ECM)?\\s*\\d{1,9}\\s*", message = "El numero tiene la forma ECM34728")
        String numeroRegistro,
        @NotBlank(message = "El documento es obligatorio")
        @Size(max = 30, message = "El documento es demasiado largo") String numeroDocumento,
        /* Opcional: alturas y confinados numeran por separado y un numero puede existir en los dos. */
        ProgramaFormacion programa) {
}

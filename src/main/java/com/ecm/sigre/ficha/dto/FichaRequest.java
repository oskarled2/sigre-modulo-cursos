package com.ecm.sigre.ficha.dto;

import com.ecm.sigre.ficha.model.RegimenSalud;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Datos generales de la ficha. */
public record FichaRequest(
        @NotNull(message = "La fecha de nacimiento es obligatoria")
        @Past(message = "La fecha de nacimiento no es valida") LocalDate fechaNacimiento,
        @NotBlank(message = "El telefono es obligatorio")
        @Pattern(regexp = TELEFONO, message = "El telefono no es valido") String telefono,
        @Size(max = 200) String empresa,
        @NotBlank(message = "El cargo es obligatorio") @Size(max = 100) String cargo,
        @Size(max = 60) String areaTrabajo,
        @Size(max = 60) String sector,
        @NotBlank(message = "El nivel educativo es obligatorio") @Size(max = 60) String nivelEducativo,
        @NotNull(message = "Indica si sabe leer y escribir") Boolean leeYEscribe,
        @NotNull(message = "El regimen es obligatorio") RegimenSalud regimen,
        @NotBlank(message = "La ARL es obligatoria") @Size(max = 80) String arl,
        @NotBlank(message = "La EPS es obligatoria") @Size(max = 80) String eps,
        @Size(max = 80) String afp,
        @NotBlank(message = "El contacto de emergencia es obligatorio") @Size(max = 150) String contactoEmergencia,
        @NotBlank(message = "El telefono de emergencia es obligatorio")
        @Pattern(regexp = TELEFONO, message = "El telefono de emergencia no es valido") String telefonoEmergencia) {

    static final String TELEFONO = "\\+?[0-9 ()-]{7,19}";
}

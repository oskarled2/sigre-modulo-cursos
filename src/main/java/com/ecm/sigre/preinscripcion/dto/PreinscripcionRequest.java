package com.ecm.sigre.preinscripcion.dto;

import com.ecm.sigre.ficha.dto.FichaRequest;
import com.ecm.sigre.usuarios.model.TipoDocumento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Formulario publico. No pide datos de salud: se registran despues, con la cuenta y su propia autorizacion. */
public record PreinscripcionRequest(
        @NotNull(message = "Elige un curso") Long idCurso,
        @NotNull(message = "El tipo de documento es obligatorio") TipoDocumento tipoDocumento,
        @NotBlank(message = "El numero de documento es obligatorio") @Size(max = 30) String numeroDocumento,
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 100) String nombre,
        @NotBlank(message = "El apellido es obligatorio") @Size(max = 100) String apellido,
        @NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no es valido")
        @Size(max = 100) String correo,
        @NotNull(message = "Completa los datos de la ficha") @Valid FichaRequest datos,
        @NotNull(message = "Debes autorizar el uso de tus datos")
        @AssertTrue(message = "Debes autorizar el uso de tus datos") Boolean autoriza,
        String versionAutorizacion) {

    /** Evita que los datos personales lleguen a los registros del servidor. */
    @Override
    public String toString() {
        return "PreinscripcionRequest[datos ocultos]";
    }
}

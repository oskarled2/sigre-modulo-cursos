package com.ecm.sigre.usuarios.dto;

import com.ecm.sigre.usuarios.model.TipoDocumento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos de una cuenta de participante o instructor.
 *
 * @param licencia obligatoria para los instructores; no se admite en los participantes
 * @param arl      opcional y solo para participantes; si falta al editar, la afiliacion guardada no cambia
 */
public record CuentaRequest(
        @NotNull(message = "El rol es obligatorio") RolCuenta rol,
        @NotNull(message = "El tipo de documento es obligatorio") TipoDocumento tipoDocumento,
        @NotBlank(message = "El numero de documento es obligatorio") @Size(max = 30) String numeroDocumento,
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 100) String nombre,
        @NotBlank(message = "El apellido es obligatorio") @Size(max = 100) String apellido,
        @NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no es valido")
        @Size(max = 100) String correo,
        @Valid LicenciaDatos licencia,
        @Valid ArlDatos arl) {
}

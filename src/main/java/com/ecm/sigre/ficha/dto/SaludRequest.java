package com.ecm.sigre.ficha.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos de salud. Solo se aceptan con la autorizacion expresa del participante. */
public record SaludRequest(
        @AssertTrue(message = "Sin la autorizacion no se pueden guardar datos de salud")
        @NotNull(message = "Sin la autorizacion no se pueden guardar datos de salud") Boolean autoriza,
        @NotBlank(message = "Falta la version del texto de autorizacion") String versionAutorizacion,
        @Pattern(regexp = "A|B|AB|O", message = "El grupo sanguineo debe ser A, B, AB u O") String grupoSanguineo,
        @Pattern(regexp = "[+-]", message = "El factor RH debe ser + o -") String factorRh,
        Boolean tieneAlergias,
        @Size(max = 300) String alergias,
        Boolean tomaMedicamentos,
        @Size(max = 300) String medicamentos,
        @Size(max = 300) String lesionesRecientes,
        @Size(max = 300) String enfermedadesActuales,
        Boolean examenMedicoApto,
        Boolean consumioAlcohol24h,
        Boolean consumioSustancias24h) {

    @JsonIgnore
    @AssertTrue(message = "Escribe cuales alergias")
    public boolean isDetalleAlergias() {
        return !Boolean.TRUE.equals(tieneAlergias) || alergias != null && !alergias.isBlank();
    }

    @JsonIgnore
    @AssertTrue(message = "Escribe cuales medicamentos")
    public boolean isDetalleMedicamentos() {
        return !Boolean.TRUE.equals(tomaMedicamentos) || medicamentos != null && !medicamentos.isBlank();
    }

    /** Evita que los datos de salud lleguen a los registros del servidor. */
    @Override
    public String toString() {
        return "SaludRequest[datos ocultos]";
    }
}

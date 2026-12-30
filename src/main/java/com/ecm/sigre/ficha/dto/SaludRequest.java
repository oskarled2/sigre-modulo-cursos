package com.ecm.sigre.ficha.dto;

import com.ecm.sigre.ficha.model.DatosSalud;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Datos de salud. Solo se aceptan con la autorizacion expresa del participante.
 *
 * <p>{@code autoriza} y {@code versionAutorizacion} son obligatorios salvo cuando el personal corrige datos que ya
 * tienen autorizacion. {@code fechaFirma} es obligatoria cuando el personal transcribe un formato firmado.
 * El consumo de alcohol o sustancias se declara aparte, con {@link ConsumoRequest}.</p>
 */
public record SaludRequest(
        Boolean autoriza,
        String versionAutorizacion,
        @PastOrPresent(message = "La fecha de la firma no puede ser futura") LocalDate fechaFirma,
        @Pattern(regexp = "A|B|AB|O", message = "El grupo sanguineo debe ser A, B, AB u O") String grupoSanguineo,
        @Pattern(regexp = "[+-]", message = "El factor RH debe ser + o -") String factorRh,
        Boolean tieneAlergias,
        @Size(max = 300) String alergias,
        Boolean tomaMedicamentos,
        @Size(max = 300) String medicamentos,
        @Size(max = 300) String lesionesRecientes,
        @Size(max = 300) String enfermedadesActuales,
        Boolean examenMedicoApto) {

    /**
     * Solo las respuestas de salud, sin la autorizacion.
     *
     * @param previos datos ya guardados, o null; de ellos se conserva la declaracion de consumo
     */
    public DatosSalud datos(DatosSalud previos) {
        return new DatosSalud(grupoSanguineo, factorRh, tieneAlergias, alergias, tomaMedicamentos, medicamentos,
                lesionesRecientes, enfermedadesActuales, examenMedicoApto,
                previos == null ? null : previos.consumioAlcohol24h(),
                previos == null ? null : previos.consumioSustancias24h(),
                previos == null ? null : previos.fechaDeclaracion(),
                previos == null ? null : previos.declaradoPorPersonal());
    }

    @JsonIgnore
    @AssertTrue(message = "Escribe cuales alergias, o deja el campo vacio si no tiene")
    public boolean isDetalleAlergias() {
        return Boolean.TRUE.equals(tieneAlergias) == tieneTexto(alergias);
    }

    @JsonIgnore
    @AssertTrue(message = "Escribe cuales medicamentos, o deja el campo vacio si no toma")
    public boolean isDetalleMedicamentos() {
        return Boolean.TRUE.equals(tomaMedicamentos) == tieneTexto(medicamentos);
    }

    private static boolean tieneTexto(String texto) {
        return texto != null && !texto.isBlank();
    }

    /** Evita que los datos de salud lleguen a los registros del servidor. */
    @Override
    public String toString() {
        return "SaludRequest[datos ocultos]";
    }
}

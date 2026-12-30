package com.ecm.sigre.ficha.model;

import java.time.LocalDateTime;

/** Respuestas de salud de la ficha. Solo existen en memoria: en la base de datos se guardan cifradas. */
public record DatosSalud(
        String grupoSanguineo, String factorRh, Boolean tieneAlergias, String alergias, Boolean tomaMedicamentos,
        String medicamentos, String lesionesRecientes, String enfermedadesActuales, Boolean examenMedicoApto,
        Boolean consumioAlcohol24h, Boolean consumioSustancias24h,
        LocalDateTime fechaDeclaracion, Boolean declaradoPorPersonal) {

    /** Horas durante las que no se admite a quien declaro consumo. */
    private static final long HORAS_SIN_INGRESO = 24;

    /** Cambia solo la declaracion de consumo. */
    public DatosSalud conDeclaracion(boolean alcohol, boolean sustancias, LocalDateTime fecha, boolean porPersonal) {
        return new DatosSalud(grupoSanguineo, factorRh, tieneAlergias, alergias, tomaMedicamentos, medicamentos,
                lesionesRecientes, enfermedadesActuales, examenMedicoApto, alcohol, sustancias, fecha, porPersonal);
    }

    /** Declarar consumo impide el ingreso 24 horas; declarar que no hubo solo sirve para ese mismo dia. */
    public EstadoDeclaracion estadoDeclaracion(LocalDateTime ahora) {
        if (fechaDeclaracion == null) {
            return EstadoDeclaracion.PENDIENTE;
        }
        if (Boolean.TRUE.equals(consumioAlcohol24h) || Boolean.TRUE.equals(consumioSustancias24h)) {
            return fechaDeclaracion.plusHours(HORAS_SIN_INGRESO).isAfter(ahora)
                    ? EstadoDeclaracion.NO_ADMITIDO : EstadoDeclaracion.PENDIENTE;
        }
        return fechaDeclaracion.toLocalDate().equals(ahora.toLocalDate())
                ? EstadoDeclaracion.ADMITIDO : EstadoDeclaracion.PENDIENTE;
    }

    /** Evita que los datos de salud lleguen a los registros del servidor. */
    @Override
    public String toString() {
        return "DatosSalud[datos ocultos]";
    }
}

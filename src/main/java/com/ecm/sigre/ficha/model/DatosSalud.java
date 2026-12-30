package com.ecm.sigre.ficha.model;

/** Respuestas de salud de la ficha. Solo existen en memoria: en la base de datos se guardan cifradas. */
public record DatosSalud(
        String grupoSanguineo, String factorRh, Boolean tieneAlergias, String alergias, Boolean tomaMedicamentos,
        String medicamentos, String lesionesRecientes, String enfermedadesActuales, Boolean examenMedicoApto,
        Boolean consumioAlcohol24h, Boolean consumioSustancias24h) {

    /** Evita que los datos de salud lleguen a los registros del servidor. */
    @Override
    public String toString() {
        return "DatosSalud[datos ocultos]";
    }
}

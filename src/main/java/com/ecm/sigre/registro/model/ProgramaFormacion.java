package com.ecm.sigre.registro.model;

import java.util.Locale;

/** Programa de formacion; cada uno tiene su propia numeracion de certificados y sus requisitos. */
public enum ProgramaFormacion {
    ALTURAS,
    CONFINADOS;

    /** Programa que sugiere el nombre de un curso, o null si no es de alturas ni de confinados. */
    public static ProgramaFormacion deducir(String nombreCurso) {
        String nombre = nombreCurso.toLowerCase(Locale.ROOT);
        return nombre.contains("confinado") ? CONFINADOS : nombre.contains("altura") ? ALTURAS : null;
    }
}

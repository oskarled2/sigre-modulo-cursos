package com.ecm.sigre.registro.model;

import java.util.Locale;

/** Programa de formacion; cada uno tiene su propia numeracion de certificados y sus requisitos. */
public enum ProgramaFormacion {
    ALTURAS("Resolución 4272 de 2021"),
    CONFINADOS("Resolución 0491 de 2020");

    private final String resolucion;

    ProgramaFormacion(String resolucion) {
        this.resolucion = resolucion;
    }

    /** Norma vigente que se imprime en el diploma. */
    public String getResolucion() {
        return resolucion;
    }

    /** Programa que sugiere el nombre de un curso, o null si no es de alturas ni de confinados. */
    public static ProgramaFormacion deducir(String nombreCurso) {
        String nombre = nombreCurso.toLowerCase(Locale.ROOT);
        return nombre.contains("confinado") ? CONFINADOS : nombre.contains("altura") ? ALTURAS : null;
    }
}

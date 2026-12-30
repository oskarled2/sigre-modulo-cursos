package com.ecm.sigre.ficha.model;

/** Resultado de la declaracion de consumo de alcohol o sustancias que se pide para ingresar a la capacitacion. */
public enum EstadoDeclaracion {
    /** No ha respondido hoy. */
    PENDIENTE,
    /** Hoy declaro que no consumio. */
    ADMITIDO,
    /** Declaro consumo hace menos de 24 horas. */
    NO_ADMITIDO
}

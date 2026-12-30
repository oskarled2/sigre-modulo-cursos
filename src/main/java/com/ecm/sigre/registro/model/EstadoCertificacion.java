package com.ecm.sigre.registro.model;

/** Estado de una certificacion del registro de E.C.M. */
public enum EstadoCertificacion {
    /** Los datos son coherentes. */
    VALIDA,
    /** La fila original tiene un dato dudoso y E.C.M. debe confirmarlo. */
    POR_REVISAR,
    /** El numero de registro fue anulado. */
    ANULADA
}

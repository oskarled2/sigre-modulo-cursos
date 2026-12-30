package com.ecm.sigre.usuarios.model;

/**
 * Tipos de documento de identidad admitidos (dominio de la columna tipo_documento).
 */
public enum TipoDocumento {
    /** Cedula de ciudadania. */
    CC,
    /** Cedula de extranjeria. */
    CE,
    /** Permiso por proteccion temporal. */
    PPT,
    /** Permiso especial de permanencia. */
    PEP,
    /** Pasaporte. */
    PASAPORTE
}

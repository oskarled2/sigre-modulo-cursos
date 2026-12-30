package com.ecm.sigre.usuarios.dto;

/** Cuenta con su clave temporal. Es la unica vez que la clave se puede ver: en la base solo queda el hash. */
public record ClaveTemporalResponse(CuentaResponse cuenta, String claveTemporal) {

    /** Evita que la clave aparezca en los registros. */
    @Override
    public String toString() {
        return "ClaveTemporalResponse[cuenta=" + cuenta.id() + ", clave oculta]";
    }
}

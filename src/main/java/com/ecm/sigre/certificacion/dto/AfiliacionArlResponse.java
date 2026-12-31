package com.ecm.sigre.certificacion.dto;

import com.ecm.sigre.usuarios.model.AfiliacionArl;

import java.time.LocalDate;

/**
 * Afiliacion a ARL de un usuario.
 *
 * @param idUsuario            usuario afiliado
 * @param nombreArl            nombre de la ARL
 * @param nivelRiesgo          nivel de riesgo (I a V)
 * @param fechaInicioCobertura inicio de la cobertura
 * @param fechaFinCobertura    fin de la cobertura
 */
public record AfiliacionArlResponse(Long idUsuario, String nombreArl, String nivelRiesgo,
                                    LocalDate fechaInicioCobertura, LocalDate fechaFinCobertura) {

    /**
     * Convierte una afiliacion en su representacion de respuesta.
     *
     * @param a afiliacion
     * @return respuesta
     */
    public static AfiliacionArlResponse desde(AfiliacionArl a) {
        return new AfiliacionArlResponse(a.getUsuario().getId(), a.getNombreArl(), a.getNivelRiesgo(),
                a.getFechaInicioCobertura(), a.getFechaFinCobertura());
    }
}

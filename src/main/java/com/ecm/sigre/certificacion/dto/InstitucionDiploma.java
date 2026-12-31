package com.ecm.sigre.certificacion.dto;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Datos de E.C.M. que se imprimen en el diploma. Llegan por configuracion y no se guardan en el codigo: con ellos
 * cualquiera podria imitar un diploma. Los que faltan no se imprimen.
 */
@ConfigurationProperties("sigre.diploma")
public record InstitucionDiploma(
        @DefaultValue("ECM TRAINING CENTER HSEQ SAS") String nombre,
        @DefaultValue("Cartagena") String ciudad,
        String nit, String licencia, String aprobacion, String certificacion,
        String representante, String licenciaRepresentante,
        String correo, String direccion, String web, String telefono) {
}

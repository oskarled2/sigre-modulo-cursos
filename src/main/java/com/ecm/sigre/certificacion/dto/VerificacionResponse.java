package com.ecm.sigre.certificacion.dto;

/**
 * Resultado de la verificacion publica de un certificado.
 *
 * @param certificado datos del certificado
 * @param integro     el hash guardado coincide con los datos
 * @param vigente     el certificado no ha vencido
 */
public record VerificacionResponse(CertificadoResponse certificado, boolean integro, boolean vigente) {
}

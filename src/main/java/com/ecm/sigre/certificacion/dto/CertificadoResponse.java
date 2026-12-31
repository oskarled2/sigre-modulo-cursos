package com.ecm.sigre.certificacion.dto;

import com.ecm.sigre.certificacion.model.Certificado;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Datos publicos de un certificado.
 *
 * @param numero           numero consecutivo
 * @param hash             hash SHA-256 de los datos certificados
 * @param fechaExpedicion  fecha de expedicion
 * @param fechaVencimiento fecha de vencimiento
 * @param idInscripcion    inscripcion aprobada
 * @param idUsuario        titular
 * @param nombreUsuario    nombre del titular
 * @param nombreCurso      curso aprobado
 * @param duracionHoras    intensidad horaria
 * @param notaDefinitiva   nota definitiva
 */
public record CertificadoResponse(
        String numero,
        String hash,
        LocalDate fechaExpedicion,
        LocalDate fechaVencimiento,
        Long idInscripcion,
        Long idUsuario,
        String nombreUsuario,
        String nombreCurso,
        Integer duracionHoras,
        BigDecimal notaDefinitiva
) {

    /**
     * Convierte un certificado en su representacion de respuesta.
     *
     * @param c certificado
     * @return respuesta
     */
    public static CertificadoResponse desde(Certificado c) {
        return new CertificadoResponse(c.getNumero(), c.getHash(), c.getFechaExpedicion(), c.getFechaVencimiento(),
                c.getInscripcion().getId(), c.getIdUsuario(), c.getNombreUsuario(), c.getNombreCurso(),
                c.getDuracionHoras(), c.getNotaDefinitiva());
    }
}

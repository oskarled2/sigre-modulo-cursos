package com.ecm.sigre.certificacion.dto;

import com.ecm.sigre.certificacion.model.Certificado;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Certificado en el listado de la administracion y de los instructores. */
public record CertificadoEmitidoResponse(String numero, Long idInscripcion, String nombreUsuario, String nombreCurso,
                                         String nombreInstructor, BigDecimal notaDefinitiva,
                                         LocalDate fechaExpedicion, LocalDate fechaVencimiento,
                                         boolean vigente, boolean integro) {

    public static CertificadoEmitidoResponse desde(Certificado c, LocalDate hoy) {
        return new CertificadoEmitidoResponse(c.getNumero(), c.getInscripcion().getId(), c.getNombreUsuario(),
                c.getNombreCurso(), c.getInscripcion().getCursoEvento().getInstructor().getUsuario().nombreCompleto(),
                c.getNotaDefinitiva(), c.getFechaExpedicion(), c.getFechaVencimiento(), c.estaVigente(hoy),
                c.esIntegro());
    }
}

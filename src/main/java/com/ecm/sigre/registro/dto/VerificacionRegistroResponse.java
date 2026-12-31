package com.ecm.sigre.registro.dto;

import com.ecm.sigre.registro.model.EstadoCertificacion;
import com.ecm.sigre.registro.model.RegistroCertificacion;

import java.time.LocalDate;

/** Respuesta publica. {@code vigente} es null si E.C.M. no ha definido la vigencia del nivel. */
public record VerificacionRegistroResponse(String numeroRegistro, String nombreParticipante, String nivel,
                                           LocalDate fechaFin, LocalDate fechaVencimiento,
                                           EstadoCertificacion estado, Boolean vigente) {

    public static VerificacionRegistroResponse desde(RegistroCertificacion r, LocalDate hoy) {
        LocalDate vence = r.fechaVencimiento();
        Boolean vigente = r.getEstado() == EstadoCertificacion.ANULADA ? Boolean.FALSE
                : r.getEstado() == EstadoCertificacion.POR_REVISAR || vence == null ? null
                : Boolean.valueOf(!vence.isBefore(hoy));
        return new VerificacionRegistroResponse(r.getNumeroRegistro(), r.getParticipante().nombreCompleto(),
                r.getNivel() == null ? null : r.getNivel().getNombre(), r.getFechaFin(), vence, r.getEstado(), vigente);
    }
}

package com.ecm.sigre.registro.dto;

import com.ecm.sigre.registro.model.EstadoCertificacion;
import com.ecm.sigre.registro.model.ProgramaFormacion;
import com.ecm.sigre.registro.model.RegistroCertificacion;
import com.ecm.sigre.usuarios.model.TipoDocumento;

import java.time.LocalDate;

/** Certificacion con todos los datos que necesita el diploma. Los que faltan llegan en null. */
public record CertificacionResponse(
        Long id, String numeroRegistro, ProgramaFormacion programa, EstadoCertificacion estado, String observacion,
        String nombreParticipante, TipoDocumento tipoDocumento, String numeroDocumento,
        String nivel, Integer duracionHoras, String resolucion,
        LocalDate fechaInicio, LocalDate fechaFin, LocalDate fechaVencimiento,
        String empresa, String nit, String representanteLegal, String arl, String cargo, String entrenador) {

    public static CertificacionResponse desde(RegistroCertificacion r) {
        var p = r.getParticipante();
        var n = r.getNivel();
        var e = r.getEmpresa();
        return new CertificacionResponse(r.getId(), r.getNumeroRegistro(), r.getPrograma(), r.getEstado(),
                r.getObservacion(),
                p == null ? null : p.nombreCompleto(), p == null ? null : p.getTipoDocumento(),
                p == null ? null : p.getNumeroDocumento(),
                n == null ? null : n.getNombre(), n == null ? null : n.getDuracionHoras(),
                n == null ? null : n.getResolucion(),
                r.getFechaInicio(), r.getFechaFin(), r.fechaVencimiento(),
                e == null ? null : e.getNombre(), e == null ? null : e.getNit(),
                e == null ? null : e.getRepresentanteLegal(), r.getArl(), r.getCargo(), r.getEntrenador());
    }
}

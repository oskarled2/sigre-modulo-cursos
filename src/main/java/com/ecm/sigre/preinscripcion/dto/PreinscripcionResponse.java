package com.ecm.sigre.preinscripcion.dto;

import com.ecm.sigre.cursos.model.CursoEvento;
import com.ecm.sigre.cursos.model.ReglasTsa;
import com.ecm.sigre.ficha.dto.FichaRequest;
import com.ecm.sigre.preinscripcion.model.EstadoPreinscripcion;
import com.ecm.sigre.preinscripcion.model.Preinscripcion;
import com.ecm.sigre.usuarios.model.TipoDocumento;
import com.ecm.sigre.usuarios.model.Usuario;

import java.time.LocalDateTime;

/** Solicitud para revisar. {@code datos} solo viene mientras esta pendiente. */
public record PreinscripcionResponse(
        Long id, Long idCurso, String nombreCurso, LocalDateTime fechaInicioCurso, boolean requiereArl,
        TipoDocumento tipoDocumento, String numeroDocumento, String nombre, String apellido, String correo,
        String telefono, FichaRequest datos, LocalDateTime fechaSolicitud, EstadoPreinscripcion estado,
        String motivoRechazo, LocalDateTime fechaRevision, CuentaExistente cuentaExistente) {

    /** Cuenta que ya tiene ese documento, para que el personal compruebe que es la misma persona. */
    public record CuentaExistente(String nombre, String correo) {
    }

    public static PreinscripcionResponse desde(Preinscripcion p, FichaRequest datos, Usuario cuenta) {
        CursoEvento curso = p.getCurso();
        return new PreinscripcionResponse(p.getId(), curso.getId(), curso.getNombre(), curso.getFechaInicio(),
                ReglasTsa.requiereArl(curso.getNombre()), p.getTipoDocumento(), p.getNumeroDocumento(),
                p.getNombre(), p.getApellido(), p.getCorreo(), p.getTelefono(), datos, p.getFechaSolicitud(),
                p.getEstado(), p.getMotivoRechazo(), p.getFechaRevision(),
                cuenta == null ? null : new CuentaExistente(cuenta.nombreCompleto(), cuenta.getCorreo()));
    }
}

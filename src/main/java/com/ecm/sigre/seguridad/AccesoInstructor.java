package com.ecm.sigre.seguridad;

import com.ecm.sigre.cursos.model.EstadoInscripcion;
import com.ecm.sigre.cursos.model.ReglasTsa;
import com.ecm.sigre.cursos.repository.CursoEventoRepository;
import com.ecm.sigre.cursos.repository.InscripcionRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Limita al instructor a los cursos que tiene a cargo. Se usa en las anotaciones {@code @PreAuthorize}. */
@Component("accesoInstructor")
public class AccesoInstructor {

    private final Permisos permisos;
    private final CursoEventoRepository cursos;
    private final InscripcionRepository inscripciones;

    public AccesoInstructor(Permisos permisos, CursoEventoRepository cursos, InscripcionRepository inscripciones) {
        this.permisos = permisos;
        this.cursos = cursos;
        this.inscripciones = inscripciones;
    }

    /** El curso esta a su cargo. */
    public boolean dictaCurso(Authentication sesion, Long idCurso) {
        return permisos.esInstructor(sesion)
                && cursos.existsByIdAndInstructorUsuarioId(idCurso, Permisos.idUsuario(sesion));
    }

    /** La inscripcion es de un curso a su cargo. */
    public boolean dictaInscripcion(Authentication sesion, Long idInscripcion) {
        return permisos.esInstructor(sesion)
                && inscripciones.existsByIdAndCursoEventoInstructorUsuarioId(idInscripcion, Permisos.idUsuario(sesion));
    }

    /** El codigo QR es de un curso a su cargo. Un codigo mal escrito pasa para que el servicio explique el error. */
    public boolean dictaCodigoQr(Authentication sesion, String codigoQr) {
        return permisos.esInstructor(sesion) && ReglasTsa.leerCodigoQr(codigoQr)
                .map(leido -> dictaInscripcion(sesion, leido[0])).orElse(true);
    }

    /** El usuario tiene una inscripcion activa en un curso a su cargo. */
    public boolean leDictaA(Authentication sesion, Long idUsuario) {
        return permisos.esInstructor(sesion)
                && inscripciones.existsByUsuarioIdAndCursoEventoInstructorUsuarioIdAndEstadoNot(
                        idUsuario, Permisos.idUsuario(sesion), EstadoInscripcion.CANCELADO);
    }
}

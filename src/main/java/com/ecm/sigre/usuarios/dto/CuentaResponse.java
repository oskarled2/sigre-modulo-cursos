package com.ecm.sigre.usuarios.dto;

import com.ecm.sigre.usuarios.model.AfiliacionArl;
import com.ecm.sigre.usuarios.model.Instructor;
import com.ecm.sigre.usuarios.model.TipoDocumento;
import com.ecm.sigre.usuarios.model.Usuario;

import java.time.LocalDateTime;

/**
 * Cuenta de un participante o instructor.
 *
 * @param idInstructor     registro de instructor, o null si es participante
 * @param debeCambiarClave todavia tiene una clave temporal
 * @param cursosPendientes cursos sin terminar a cargo del instructor
 */
public record CuentaResponse(Long id, Long idInstructor, String rol, TipoDocumento tipoDocumento,
                             String numeroDocumento, String nombre, String apellido, String correo, boolean activo,
                             boolean debeCambiarClave, LocalDateTime fechaRegistro, LicenciaDatos licencia,
                             ArlDatos arl, long cursosPendientes) {

    /** El instructor y la afiliacion pueden ser null. */
    public static CuentaResponse desde(Usuario u, Instructor i, AfiliacionArl a, long cursosPendientes) {
        return new CuentaResponse(u.getId(), i == null ? null : i.getId(), u.getRol().getNombre(),
                u.getTipoDocumento(), u.getNumeroDocumento(), u.getNombre(), u.getApellido(), u.getCorreo(),
                u.isActivo(), u.isDebeCambiarClave(), u.getFechaRegistro(),
                i == null ? null : LicenciaDatos.desde(i), a == null ? null : ArlDatos.desde(a), cursosPendientes);
    }
}

package com.ecm.sigre.certificacion.dto;

import com.ecm.sigre.cursos.model.DisenoDiploma;
import com.ecm.sigre.registro.model.ProgramaFormacion;
import com.ecm.sigre.usuarios.model.TipoDocumento;

import java.time.LocalDate;

/** Todo lo que se imprime en un diploma. Lo que no se conoce llega en null y no se imprime. */
public record DiplomaResponse(
        DisenoDiploma diseno, String numero, String nombreParticipante,
        TipoDocumento tipoDocumento, String numeroDocumento,
        String nombreCurso, ProgramaFormacion programa, Integer duracionHoras, String resolucion,
        LocalDate fechaInicio, LocalDate fechaFin, LocalDate fechaExpedicion, LocalDate fechaVencimiento,
        String empresa, String nitEmpresa, String representanteEmpresa, String arl,
        String entrenador, String licenciaEntrenador,
        InstitucionDiploma institucion) {
}

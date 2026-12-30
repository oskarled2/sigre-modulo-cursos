package com.ecm.sigre.certificacion.service;

import com.ecm.sigre.certificacion.dto.DiplomaResponse;
import com.ecm.sigre.certificacion.dto.InstitucionDiploma;
import com.ecm.sigre.certificacion.model.Certificado;
import com.ecm.sigre.common.exception.RecursoNoEncontradoException;
import com.ecm.sigre.common.exception.ReglaNegocioException;
import com.ecm.sigre.cursos.model.CursoEvento;
import com.ecm.sigre.cursos.model.Inscripcion;
import com.ecm.sigre.cursos.repository.InscripcionRepository;
import com.ecm.sigre.ficha.model.FichaInscripcion;
import com.ecm.sigre.ficha.repository.FichaInscripcionRepository;
import com.ecm.sigre.registro.model.Empresa;
import com.ecm.sigre.registro.repository.EmpresaRepository;
import com.ecm.sigre.usuarios.model.AfiliacionArl;
import com.ecm.sigre.usuarios.model.Instructor;
import com.ecm.sigre.usuarios.model.Usuario;
import com.ecm.sigre.usuarios.repository.AfiliacionArlRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Reune los datos que se imprimen en el diploma de un curso aprobado. */
@Service
public class DiplomaService {

    private final InscripcionRepository inscripciones;
    private final FichaInscripcionRepository fichas;
    private final EmpresaRepository empresas;
    private final AfiliacionArlRepository afiliaciones;
    private final InstitucionDiploma institucion;

    public DiplomaService(InscripcionRepository inscripciones, FichaInscripcionRepository fichas,
                          EmpresaRepository empresas, AfiliacionArlRepository afiliaciones,
                          InstitucionDiploma institucion) {
        this.inscripciones = inscripciones;
        this.fichas = fichas;
        this.empresas = empresas;
        this.afiliaciones = afiliaciones;
        this.institucion = institucion;
    }

    /** Datos del diploma; no se entrega si el certificado fue alterado en la base de datos. */
    @Transactional(readOnly = true)
    public DiplomaResponse obtener(Long idInscripcion) {
        Inscripcion inscripcion = inscripciones.findById(idInscripcion)
                .filter(i -> i.getCertificado() != null)
                .orElseThrow(() -> new RecursoNoEncontradoException("Esta inscripcion no tiene certificado"));
        Certificado certificado = inscripcion.getCertificado();
        if (!certificado.esIntegro()) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "Los datos del certificado fueron alterados y el diploma no se puede generar");
        }
        CursoEvento curso = inscripcion.getCursoEvento();
        Usuario titular = inscripcion.getUsuario();
        Instructor instructor = curso.getInstructor();
        Optional<FichaInscripcion> ficha = fichas.findByInscripcionId(idInscripcion);
        String nombreEmpresa = ficha.map(FichaInscripcion::getEmpresa).map(String::trim)
                .filter(e -> !e.isEmpty()).orElse(null);
        Optional<Empresa> empresa = Optional.ofNullable(nombreEmpresa)
                .flatMap(empresas::findFirstByNombreIgnoreCaseOrderById);

        return new DiplomaResponse(curso.getDisenoDiploma(), certificado.getNumero(), certificado.getNombreUsuario(),
                titular.getTipoDocumento(), titular.getNumeroDocumento(),
                certificado.getNombreCurso(), curso.getPrograma(), certificado.getDuracionHoras(),
                curso.getPrograma() == null ? null : curso.getPrograma().getResolucion(),
                curso.getFechaInicio().toLocalDate(), curso.getFechaFin().toLocalDate(),
                certificado.getFechaExpedicion(), certificado.getFechaVencimiento(),
                nombreEmpresa, empresa.map(Empresa::getNit).orElse(null),
                empresa.map(Empresa::getRepresentanteLegal).orElse(null),
                ficha.map(FichaInscripcion::getArl).filter(a -> !a.isBlank())
                        .or(() -> afiliaciones.findFirstByUsuarioIdOrderByFechaFinCoberturaDesc(titular.getId())
                                .map(AfiliacionArl::getNombreArl)).orElse(null),
                instructor.getUsuario().nombreCompleto(), instructor.getNumeroLicencia(), institucion);
    }
}

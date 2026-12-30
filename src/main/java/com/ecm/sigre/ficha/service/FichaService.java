package com.ecm.sigre.ficha.service;

import com.ecm.sigre.common.exception.RecursoNoEncontradoException;
import com.ecm.sigre.common.exception.ReglaNegocioException;
import com.ecm.sigre.cursos.model.Inscripcion;
import com.ecm.sigre.cursos.repository.InscripcionRepository;
import com.ecm.sigre.ficha.dto.FichaRequest;
import com.ecm.sigre.ficha.dto.FichaResponse;
import com.ecm.sigre.ficha.dto.SaludRequest;
import com.ecm.sigre.ficha.dto.SaludResponse;
import com.ecm.sigre.ficha.model.AutorizacionSalud;
import com.ecm.sigre.ficha.model.FichaInscripcion;
import com.ecm.sigre.ficha.model.FichaSalud;
import com.ecm.sigre.ficha.model.MedioAutorizacion;
import com.ecm.sigre.ficha.model.RequisitoInscripcion;
import com.ecm.sigre.ficha.repository.FichaInscripcionRepository;
import com.ecm.sigre.ficha.repository.FichaSaludRepository;
import com.ecm.sigre.registro.model.ProgramaFormacion;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;

/** Ficha de inscripcion, datos de salud y documentos recibidos. */
@Service
@Transactional(readOnly = true)
public class FichaService {

    private final InscripcionRepository inscripciones;
    private final FichaInscripcionRepository fichas;
    private final FichaSaludRepository salud;
    private final Clock reloj;

    public FichaService(InscripcionRepository inscripciones, FichaInscripcionRepository fichas,
                        FichaSaludRepository salud, Clock reloj) {
        this.inscripciones = inscripciones;
        this.fichas = fichas;
        this.salud = salud;
        this.reloj = reloj;
    }

    /** Consulta la ficha, sin datos de salud. */
    public FichaResponse obtener(Long idInscripcion) {
        return respuesta(buscarFicha(idInscripcion));
    }

    /** Crea o reemplaza los datos generales. */
    @Transactional
    public FichaResponse guardar(Long idInscripcion, FichaRequest solicitud) {
        Inscripcion inscripcion = inscripcionActiva(idInscripcion);
        FichaInscripcion ficha = fichas.findByInscripcionId(idInscripcion)
                .orElseGet(() -> new FichaInscripcion(inscripcion));
        ficha.actualizar(solicitud, LocalDateTime.now(reloj));
        return respuesta(fichas.save(ficha));
    }

    /** Marca los documentos recibidos. */
    @Transactional
    public FichaResponse marcarRequisitos(Long idInscripcion, Set<RequisitoInscripcion> entregados) {
        FichaInscripcion ficha = buscarFicha(idInscripcion);
        if (!RequisitoInscripcion.de(programa(ficha)).containsAll(entregados)) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST, "Hay requisitos que no son de este programa");
        }
        ficha.marcarRequisitos(entregados);
        return respuesta(ficha);
    }

    /** Consulta los datos de salud. */
    public SaludResponse obtenerSalud(Long idInscripcion) {
        return SaludResponse.desde(buscarSalud(idInscripcion));
    }

    /** Guarda los datos de salud con la constancia de quien registro la autorizacion y por que medio. */
    @Transactional
    public SaludResponse guardarSalud(Long idInscripcion, SaludRequest solicitud, Long idUsuario) {
        Inscripcion inscripcion = inscripcionActiva(idInscripcion);
        if (!AutorizacionSalud.VIGENTE.version().equals(solicitud.versionAutorizacion())) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "El texto de autorizacion cambio. Leelo de nuevo antes de aceptar");
        }
        FichaInscripcion ficha = buscarFicha(idInscripcion);
        FichaSalud datos = salud.findByFichaInscripcionId(idInscripcion).orElseGet(() -> new FichaSalud(ficha));
        MedioAutorizacion medio = inscripcion.getUsuario().getId().equals(idUsuario)
                ? MedioAutorizacion.APLICACION : MedioAutorizacion.FORMATO_FIRMADO;
        datos.actualizar(solicitud, medio, idUsuario, LocalDateTime.now(reloj));
        return SaludResponse.desde(salud.save(datos));
    }

    /** Elimina los datos de salud cuando el participante retira la autorizacion. La ficha se conserva. */
    @Transactional
    public void eliminarSalud(Long idInscripcion) {
        salud.delete(buscarSalud(idInscripcion));
    }

    private FichaResponse respuesta(FichaInscripcion ficha) {
        return FichaResponse.desde(ficha, programa(ficha),
                salud.existsByFichaInscripcionId(ficha.getInscripcion().getId()));
    }

    /** El curso aun no guarda su programa: se deduce del nombre, como la regla de la ARL. */
    private static ProgramaFormacion programa(FichaInscripcion ficha) {
        String curso = ficha.getInscripcion().getCursoEvento().getNombre().toLowerCase(Locale.ROOT);
        return curso.contains("confinado") ? ProgramaFormacion.CONFINADOS : ProgramaFormacion.ALTURAS;
    }

    private Inscripcion inscripcionActiva(Long idInscripcion) {
        Inscripcion inscripcion = inscripciones.findById(idInscripcion).orElseThrow(() ->
                new RecursoNoEncontradoException("No existe una inscripcion con id " + idInscripcion));
        if (!inscripcion.estaActiva()) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT, "La inscripcion esta cancelada");
        }
        return inscripcion;
    }

    private FichaInscripcion buscarFicha(Long idInscripcion) {
        return fichas.findByInscripcionId(idInscripcion).orElseThrow(() ->
                new RecursoNoEncontradoException("La inscripcion todavia no tiene ficha"));
    }

    private FichaSalud buscarSalud(Long idInscripcion) {
        return salud.findByFichaInscripcionId(idInscripcion).orElseThrow(() ->
                new RecursoNoEncontradoException("No hay datos de salud registrados"));
    }
}

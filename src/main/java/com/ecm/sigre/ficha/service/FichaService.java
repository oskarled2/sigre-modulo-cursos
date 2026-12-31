package com.ecm.sigre.ficha.service;

import com.ecm.sigre.common.exception.RecursoNoEncontradoException;
import com.ecm.sigre.common.exception.ReglaNegocioException;
import com.ecm.sigre.cursos.model.Inscripcion;
import com.ecm.sigre.cursos.repository.InscripcionRepository;
import com.ecm.sigre.ficha.dto.ConsumoRequest;
import com.ecm.sigre.ficha.dto.DocumentoResponse;
import com.ecm.sigre.ficha.dto.FichaRequest;
import com.ecm.sigre.ficha.dto.FichaResponse;
import com.ecm.sigre.ficha.dto.SaludRequest;
import com.ecm.sigre.ficha.dto.SaludResponse;
import com.ecm.sigre.ficha.model.AutorizacionSalud;
import com.ecm.sigre.ficha.model.DatosSalud;
import com.ecm.sigre.ficha.model.EstadoDeclaracion;
import com.ecm.sigre.ficha.model.EstadoDocumento;
import com.ecm.sigre.ficha.model.FichaInscripcion;
import com.ecm.sigre.ficha.model.FichaSalud;
import com.ecm.sigre.ficha.model.MedioAutorizacion;
import com.ecm.sigre.ficha.model.RequisitoInscripcion;
import com.ecm.sigre.ficha.repository.DocumentoInscripcionRepository;
import com.ecm.sigre.ficha.repository.FichaInscripcionRepository;
import com.ecm.sigre.ficha.repository.FichaSaludRepository;
import com.ecm.sigre.registro.model.ProgramaFormacion;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Ficha de inscripcion, datos de salud y documentos recibidos. */
@Service
@Transactional(readOnly = true)
public class FichaService {

    private final InscripcionRepository inscripciones;
    private final FichaInscripcionRepository fichas;
    private final FichaSaludRepository salud;
    private final DocumentoInscripcionRepository documentos;
    private final CifradorSalud cifrador;
    private final Clock reloj;

    public FichaService(InscripcionRepository inscripciones, FichaInscripcionRepository fichas,
                        FichaSaludRepository salud, DocumentoInscripcionRepository documentos,
                        CifradorSalud cifrador, Clock reloj) {
        this.inscripciones = inscripciones;
        this.fichas = fichas;
        this.salud = salud;
        this.documentos = documentos;
        this.cifrador = cifrador;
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

    /** Marca los documentos recibidos en papel. Los que tienen un archivo aprobado no se pueden desmarcar aqui. */
    @Transactional
    public FichaResponse marcarRequisitos(Long idInscripcion, Set<RequisitoInscripcion> entregados) {
        inscripcionActiva(idInscripcion);
        FichaInscripcion ficha = buscarFicha(idInscripcion);
        entregados.forEach(r -> exigirRequisito(ficha, r));
        boolean quitaAprobado = documentos.listar(ficha.getId()).stream()
                .anyMatch(d -> d.estado() == EstadoDocumento.APROBADO && !entregados.contains(d.requisito()));
        if (quitaAprobado) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "Ese documento tiene un archivo aprobado. Pide corregirlo para quitar la marca");
        }
        ficha.marcarRequisitos(entregados, LocalDateTime.now(reloj));
        return respuesta(ficha);
    }

    /** Bloquea la inscripcion, comprueba que siga activa y devuelve su ficha. */
    @Transactional
    public FichaInscripcion fichaParaCambiar(Long idInscripcion) {
        inscripcionActiva(idInscripcion);
        return buscarFicha(idInscripcion);
    }

    /** Bloquea la inscripcion, aunque este cancelada. */
    @Transactional
    public void bloquear(Long idInscripcion) {
        buscarConBloqueo(idInscripcion);
    }

    /** Comprueba que el formato del curso pida ese documento. */
    public void exigirRequisito(FichaInscripcion ficha, RequisitoInscripcion requisito) {
        if (!RequisitoInscripcion.de(programa(ficha)).contains(requisito)) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST, "Hay requisitos que no son de este programa");
        }
    }

    /** Consulta los datos de salud. */
    public SaludResponse obtenerSalud(Long idInscripcion) {
        FichaSalud datos = buscarSalud(idInscripcion);
        return SaludResponse.desde(datos, descifrar(datos), LocalDateTime.now(reloj));
    }

    /**
     * Guarda los datos de salud. El participante autoriza al guardarlos; el personal puede corregir datos ya
     * autorizados, o transcribir un formato firmado indicando la fecha de la firma.
     */
    @Transactional
    public SaludResponse guardarSalud(Long idInscripcion, SaludRequest solicitud, Long idUsuario) {
        Inscripcion inscripcion = inscripcionActiva(idInscripcion);
        FichaInscripcion ficha = buscarFicha(idInscripcion);
        Optional<FichaSalud> existente = salud.findByFichaInscripcionId(idInscripcion);
        FichaSalud datos = existente.orElseGet(() -> new FichaSalud(ficha));
        boolean esElParticipante = inscripcion.getUsuario().getId().equals(idUsuario);
        if (esElParticipante || existente.isEmpty()) {
            registrarAutorizacion(datos, solicitud, esElParticipante, idUsuario);
        }
        return guardar(datos, solicitud.datos(existente.map(this::descifrar).orElse(null)));
    }

    /**
     * Registra si consumio alcohol o sustancias en las ultimas 24 horas. Quien declaro consumo no puede cambiar su
     * respuesta para ingresar: solo la corrige el personal. Si declara consumo despues de ingresar, se anula la
     * asistencia de ese dia para que el personal lo revise.
     */
    @Transactional
    public SaludResponse declararConsumo(Long idInscripcion, ConsumoRequest solicitud, Long idUsuario) {
        Inscripcion inscripcion = inscripcionActiva(idInscripcion);
        FichaSalud datos = buscarSalud(idInscripcion);
        DatosSalud previos = descifrar(datos);
        boolean esElParticipante = inscripcion.getUsuario().getId().equals(idUsuario);
        if (esElParticipante) {
            exigirSinConsumoReciente(previos, "Ya registraste tu declaracion. Si fue un error, comunicate con E.C.M.");
        }
        LocalDateTime ahora = LocalDateTime.now(reloj);
        DatosSalud nuevos = previos.conDeclaracion(solicitud.alcohol(), solicitud.sustancias(), ahora,
                !esElParticipante);
        if (nuevos.estadoDeclaracion(ahora) == EstadoDeclaracion.NO_ADMITIDO) {
            inscripcion.anularAsistencia(ahora.toLocalDate());
        }
        return guardar(datos, nuevos);
    }

    /**
     * Comprueba que el participante pueda ingresar hoy. El instructor recibe el mismo mensaje si declaro consumo o si
     * no ha respondido, para no revelarle un dato de salud. El personal si puede recibir a quien no usa la aplicacion.
     *
     * @throws ReglaNegocioException si no puede ingresar
     */
    public void exigirIngreso(Long idInscripcion, boolean loRegistraElPersonal) {
        EstadoDeclaracion estado = salud.findByFichaInscripcionId(idInscripcion)
                .map(s -> descifrar(s).estadoDeclaracion(LocalDateTime.now(reloj)))
                .orElse(EstadoDeclaracion.PENDIENTE);
        if (loRegistraElPersonal && estado == EstadoDeclaracion.NO_ADMITIDO) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "No se admite en la capacitacion. Revisa la declaracion en la seccion Salud de su ficha");
        }
        if (!loRegistraElPersonal && estado != EstadoDeclaracion.ADMITIDO) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT, "Antes de ingresar, el participante debe completar "
                    + "su declaracion de hoy en la aplicacion o pasar por administracion");
        }
    }

    /**
     * Elimina los datos de salud cuando el participante retira la autorizacion. La ficha se conserva. Si declaro
     * consumo se borran 24 horas despues, para que borrarlos no sirva para ingresar.
     */
    @Transactional
    public void eliminarSalud(Long idInscripcion) {
        Inscripcion inscripcion = buscarConBloqueo(idInscripcion);
        FichaSalud datos = buscarSalud(idInscripcion);
        if (inscripcion.estaActiva()) {
            exigirSinConsumoReciente(descifrar(datos),
                    "Los datos de salud se pueden borrar 24 horas despues de declarar consumo");
        }
        salud.delete(datos);
        // Los certificados medicos tambien son datos de salud
        documentos.borrar(datos.getFicha().getId(),
                Arrays.stream(RequisitoInscripcion.values()).filter(RequisitoInscripcion::esDeSalud).toList());
    }

    private void exigirSinConsumoReciente(DatosSalud datos, String mensaje) {
        if (datos.estadoDeclaracion(LocalDateTime.now(reloj)) == EstadoDeclaracion.NO_ADMITIDO) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT, mensaje);
        }
    }

    private SaludResponse guardar(FichaSalud destino, DatosSalud datos) {
        destino.actualizar(cifrador.cifrar(destino.getFicha().getId(), datos));
        return SaludResponse.desde(salud.save(destino), datos, LocalDateTime.now(reloj));
    }

    private DatosSalud descifrar(FichaSalud datos) {
        return cifrador.descifrar(datos.getFicha().getId(), datos.getDatosCifrados());
    }

    private void registrarAutorizacion(FichaSalud datos, SaludRequest solicitud, boolean esElParticipante,
                                       Long idUsuario) {
        if (!Boolean.TRUE.equals(solicitud.autoriza())) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "Sin la autorizacion no se pueden guardar datos de salud");
        }
        if (!AutorizacionSalud.VIGENTE.version().equals(solicitud.versionAutorizacion())) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "El texto de autorizacion cambio. Leelo de nuevo antes de aceptar");
        }
        LocalDateTime ahora = LocalDateTime.now(reloj);
        if (esElParticipante) {
            datos.autorizar(MedioAutorizacion.APLICACION, solicitud.versionAutorizacion(), ahora, idUsuario, ahora);
        } else if (solicitud.fechaFirma() == null) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "Indica la fecha en que el participante firmo la autorizacion en papel");
        } else {
            datos.autorizar(MedioAutorizacion.FORMATO_FIRMADO, solicitud.versionAutorizacion(),
                    solicitud.fechaFirma().atStartOfDay(), idUsuario, ahora);
        }
    }

    private FichaResponse respuesta(FichaInscripcion ficha) {
        List<DocumentoResponse> cargados = documentos.listar(ficha.getId());
        return FichaResponse.desde(ficha, programa(ficha),
                salud.existsByFichaInscripcionId(ficha.getInscripcion().getId()), cargados);
    }

    private static ProgramaFormacion programa(FichaInscripcion ficha) {
        return ficha.getInscripcion().getCursoEvento().getPrograma();
    }

    /** Bloquea la inscripcion: las acciones sobre su ficha y su cancelacion se atienden una a la vez. */
    private Inscripcion buscarConBloqueo(Long idInscripcion) {
        return inscripciones.buscarPorIdConBloqueo(idInscripcion).orElseThrow(() ->
                new RecursoNoEncontradoException("No existe una inscripcion con id " + idInscripcion));
    }

    private Inscripcion inscripcionActiva(Long idInscripcion) {
        Inscripcion inscripcion = buscarConBloqueo(idInscripcion);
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

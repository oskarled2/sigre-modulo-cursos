package com.ecm.sigre.certificacion.controller;

import com.ecm.sigre.certificacion.dto.AfiliacionArlResponse;
import com.ecm.sigre.certificacion.dto.AsistenciaRequest;
import com.ecm.sigre.certificacion.dto.CertificadoEmitidoResponse;
import com.ecm.sigre.certificacion.dto.DiplomaResponse;
import com.ecm.sigre.certificacion.dto.EvaluacionRequest;
import com.ecm.sigre.certificacion.dto.VerificacionResponse;
import com.ecm.sigre.certificacion.service.CertificacionService;
import com.ecm.sigre.certificacion.service.DiplomaService;
import com.ecm.sigre.cursos.dto.InscripcionResponse;
import com.ecm.sigre.registro.dto.PaginaResponse;
import com.ecm.sigre.seguridad.LimiteConsultaPublica;
import com.ecm.sigre.seguridad.Permisos;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST de ARL, asistencia, evaluacion y certificados, bajo la ruta {@code /api}.
 */
@RestController
@RequestMapping("/api")
public class CertificacionController {

    private final CertificacionService servicio;
    private final LimiteConsultaPublica limite;
    private final Permisos permisos;
    private final DiplomaService diplomas;

    /**
     * Crea el controlador con su servicio.
     *
     * @param servicio servicio de certificacion
     * @param limite   limite de las consultas publicas
     * @param permisos reglas de acceso
     * @param diplomas datos de los diplomas
     */
    public CertificacionController(CertificacionService servicio, LimiteConsultaPublica limite,
                                   Permisos permisos, DiplomaService diplomas) {
        this.servicio = servicio;
        this.limite = limite;
        this.permisos = permisos;
        this.diplomas = diplomas;
    }

    /**
     * Afiliacion a ARL de un usuario (404 si no tiene).
     *
     * @param idUsuario identificador del usuario
     * @return afiliacion
     */
    @GetMapping("/usuarios/{idUsuario}/arl")
    @PreAuthorize("@permisos.esAdministrativo(authentication) or @permisos.esElMismo(authentication, #p0) "
            + "or @accesoInstructor.leDictaA(authentication, #p0)")
    public AfiliacionArlResponse afiliacion(@PathVariable("idUsuario") Long idUsuario) {
        return servicio.afiliacion(idUsuario);
    }

    /**
     * Registra la asistencia con el codigo QR.
     *
     * @param solicitud codigo QR leido
     * @param sesion    sesion de quien registra
     * @return inscripcion con asistencia
     */
    @PostMapping("/asistencias")
    @PreAuthorize("@permisos.esAdministrativo(authentication) "
            + "or @accesoInstructor.dictaCodigoQr(authentication, #p0.codigoQr())")
    public InscripcionResponse registrarAsistencia(@Valid @RequestBody AsistenciaRequest solicitud,
                                                   Authentication sesion) {
        return servicio.registrarAsistencia(solicitud.codigoQr(), permisos.esAdministrativo(sesion));
    }

    /**
     * Registra las notas de una inscripcion.
     *
     * @param idInscripcion identificador de la inscripcion
     * @param solicitud     notas teorica y practica
     * @return inscripcion calificada (con certificado si aprobo)
     */
    @PostMapping("/inscripciones/{idInscripcion}/evaluacion")
    @PreAuthorize("@permisos.esAdministrativo(authentication) or @accesoInstructor.dictaInscripcion(authentication, #p0)")
    public InscripcionResponse calificar(@PathVariable("idInscripcion") Long idInscripcion,
                                         @Valid @RequestBody EvaluacionRequest solicitud) {
        return servicio.calificar(idInscripcion, solicitud.notaTeorica(), solicitud.notaPractica());
    }

    /**
     * Datos para imprimir el diploma de una inscripcion aprobada.
     *
     * @param idInscripcion identificador de la inscripcion
     * @return datos del diploma
     */
    @GetMapping("/inscripciones/{idInscripcion}/diploma")
    @PreAuthorize("@permisos.esAdministrativo(authentication) "
            + "or @accesoInstructor.dictaInscripcion(authentication, #p0) "
            + "or @inscripcionService.perteneceA(#p0, authentication.name)")
    public DiplomaResponse diploma(@PathVariable("idInscripcion") Long idInscripcion) {
        return diplomas.obtener(idInscripcion);
    }

    /**
     * Certificados emitidos: la administracion ve todos y el instructor los de sus cursos.
     *
     * @param buscar  titular, curso, numero de certificado o documento
     * @param vigente {@code true} vigentes, {@code false} vencidos, sin valor todos
     * @param pagina  pagina, desde 0
     * @param tamano  certificados por pagina
     * @param sesion  sesion de quien consulta
     * @return pagina de certificados
     */
    @GetMapping("/certificados")
    @PreAuthorize("@permisos.esAdministrativo(authentication) or @permisos.esInstructor(authentication)")
    public PaginaResponse<CertificadoEmitidoResponse> certificados(
            @RequestParam(name = "buscar", defaultValue = "") String buscar,
            @RequestParam(name = "vigente", required = false) Boolean vigente,
            @RequestParam(name = "pagina", defaultValue = "0") int pagina,
            @RequestParam(name = "tamano", defaultValue = "20") int tamano,
            Authentication sesion) {
        Long idInstructor = permisos.esAdministrativo(sesion) ? null : Permisos.idUsuario(sesion);
        return servicio.buscar(buscar, vigente, idInstructor, pagina, tamano);
    }

    /**
     * Verificacion publica de un certificado.
     *
     * @param numero numero del certificado
     * @param peticion peticion HTTP, para limitar las consultas por origen
     * @return resultado de la verificacion
     */
    @GetMapping("/certificados/{numero}/verificacion")
    public VerificacionResponse verificar(@PathVariable("numero") String numero, HttpServletRequest peticion) {
        return limite.consultar(peticion.getRemoteAddr(), () -> servicio.verificar(numero));
    }
}

package com.ecm.sigre.certificacion.controller;

import com.ecm.sigre.certificacion.dto.AfiliacionArlResponse;
import com.ecm.sigre.certificacion.dto.AsistenciaRequest;
import com.ecm.sigre.certificacion.dto.EvaluacionRequest;
import com.ecm.sigre.certificacion.dto.VerificacionResponse;
import com.ecm.sigre.certificacion.service.CertificacionService;
import com.ecm.sigre.cursos.dto.InscripcionResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST de ARL, asistencia, evaluacion y certificados, bajo la ruta {@code /api}.
 */
@RestController
@RequestMapping("/api")
public class CertificacionController {

    private final CertificacionService servicio;

    /**
     * Crea el controlador con su servicio.
     *
     * @param servicio servicio de certificacion
     */
    public CertificacionController(CertificacionService servicio) {
        this.servicio = servicio;
    }

    /**
     * Afiliacion a ARL de un usuario (404 si no tiene).
     *
     * @param idUsuario identificador del usuario
     * @return afiliacion
     */
    @GetMapping("/usuarios/{idUsuario}/arl")
    @PreAuthorize("@permisos.esPersonal(authentication) or @permisos.esElMismo(authentication, #p0)")
    public AfiliacionArlResponse afiliacion(@PathVariable("idUsuario") Long idUsuario) {
        return servicio.afiliacion(idUsuario);
    }

    /**
     * Registra la asistencia con el codigo QR.
     *
     * @param solicitud codigo QR leido
     * @return inscripcion con asistencia
     */
    @PostMapping("/asistencias")
    @PreAuthorize("@permisos.esPersonal(authentication)")
    public InscripcionResponse registrarAsistencia(@Valid @RequestBody AsistenciaRequest solicitud) {
        return servicio.registrarAsistencia(solicitud.codigoQr());
    }

    /**
     * Registra las notas de una inscripcion.
     *
     * @param idInscripcion identificador de la inscripcion
     * @param solicitud     notas teorica y practica
     * @return inscripcion calificada (con certificado si aprobo)
     */
    @PostMapping("/inscripciones/{idInscripcion}/evaluacion")
    @PreAuthorize("@permisos.esPersonal(authentication)")
    public InscripcionResponse calificar(@PathVariable("idInscripcion") Long idInscripcion,
                                         @Valid @RequestBody EvaluacionRequest solicitud) {
        return servicio.calificar(idInscripcion, solicitud.notaTeorica(), solicitud.notaPractica());
    }

    /**
     * Verificacion publica de un certificado.
     *
     * @param numero numero del certificado
     * @return resultado de la verificacion
     */
    @GetMapping("/certificados/{numero}/verificacion")
    public VerificacionResponse verificar(@PathVariable("numero") String numero) {
        return servicio.verificar(numero);
    }
}

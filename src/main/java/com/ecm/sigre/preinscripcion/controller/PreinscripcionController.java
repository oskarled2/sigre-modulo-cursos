package com.ecm.sigre.preinscripcion.controller;

import com.ecm.sigre.preinscripcion.dto.AprobacionRequest;
import com.ecm.sigre.preinscripcion.dto.AprobacionResponse;
import com.ecm.sigre.preinscripcion.dto.CursoAbiertoResponse;
import com.ecm.sigre.preinscripcion.dto.PreinscripcionRequest;
import com.ecm.sigre.preinscripcion.dto.PreinscripcionResponse;
import com.ecm.sigre.preinscripcion.dto.RechazoRequest;
import com.ecm.sigre.preinscripcion.model.AutorizacionDatos;
import com.ecm.sigre.preinscripcion.model.EstadoPreinscripcion;
import com.ecm.sigre.preinscripcion.service.PreinscripcionService;
import com.ecm.sigre.registro.dto.PaginaResponse;
import com.ecm.sigre.seguridad.LimiteConsultaPublica;
import com.ecm.sigre.seguridad.Permisos;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Preinscripcion: las rutas de {@code /api/publico} no piden sesion; la revision es de la administracion. */
@RestController
@RequestMapping("/api")
public class PreinscripcionController {

    private final PreinscripcionService servicio;
    private final LimiteConsultaPublica limite;

    public PreinscripcionController(PreinscripcionService servicio, LimiteConsultaPublica limite) {
        this.servicio = servicio;
        this.limite = limite;
    }

    @GetMapping("/publico/cursos")
    public List<CursoAbiertoResponse> cursosAbiertos() {
        return servicio.cursosAbiertos();
    }

    @GetMapping("/publico/autorizacion-datos")
    public AutorizacionDatos autorizacion() {
        return AutorizacionDatos.VIGENTE;
    }

    @PostMapping("/publico/preinscripciones")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void solicitar(@Valid @RequestBody PreinscripcionRequest solicitud, HttpServletRequest peticion) {
        limite.contarEnvio(peticion.getRemoteAddr());
        servicio.solicitar(solicitud);
    }

    @GetMapping("/preinscripciones")
    @PreAuthorize("@permisos.esAdministrativo(authentication)")
    public PaginaResponse<PreinscripcionResponse> buscar(
            @RequestParam(name = "estado", defaultValue = "PENDIENTE") EstadoPreinscripcion estado,
            @RequestParam(name = "buscar", defaultValue = "") String buscar,
            @RequestParam(name = "pagina", defaultValue = "0") int pagina,
            @RequestParam(name = "tamano", defaultValue = "20") int tamano) {
        return servicio.buscar(estado, buscar, pagina, tamano);
    }

    @PostMapping("/preinscripciones/{id}/aprobar")
    @PreAuthorize("@permisos.esAdministrativo(authentication)")
    public AprobacionResponse aprobar(@PathVariable("id") Long id, @Valid @RequestBody AprobacionRequest solicitud,
                                      Authentication sesion) {
        return servicio.aprobar(id, solicitud.arl(), Permisos.idUsuario(sesion));
    }

    @PostMapping("/preinscripciones/{id}/rechazar")
    @PreAuthorize("@permisos.esAdministrativo(authentication)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rechazar(@PathVariable("id") Long id, @Valid @RequestBody RechazoRequest solicitud,
                         Authentication sesion) {
        servicio.rechazar(id, solicitud.motivo(), Permisos.idUsuario(sesion));
    }
}

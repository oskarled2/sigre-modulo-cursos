package com.ecm.sigre.ficha.controller;

import com.ecm.sigre.ficha.dto.ConsumoRequest;
import com.ecm.sigre.ficha.dto.FichaRequest;
import com.ecm.sigre.ficha.dto.FichaResponse;
import com.ecm.sigre.ficha.dto.RequisitosRequest;
import com.ecm.sigre.ficha.dto.SaludRequest;
import com.ecm.sigre.ficha.dto.SaludResponse;
import com.ecm.sigre.ficha.model.AutorizacionSalud;
import com.ecm.sigre.ficha.service.FichaService;
import com.ecm.sigre.seguridad.Permisos;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Ficha de inscripcion. Solo entran el dueno de la inscripcion, el administrador y el coordinador;
 * el instructor no ve ni la ficha ni los datos de salud.
 */
@RestController
@RequestMapping("/api")
public class FichaController {

    private static final String DUENO_O_ADMINISTRATIVO = "@permisos.esAdministrativo(authentication) "
            + "or @inscripcionService.perteneceA(#p0, authentication.name)";

    private final FichaService servicio;

    public FichaController(FichaService servicio) {
        this.servicio = servicio;
    }

    /** Texto que se debe mostrar antes de pedir los datos de salud. */
    @GetMapping("/autorizacion-salud")
    public AutorizacionSalud autorizacion() {
        return AutorizacionSalud.VIGENTE;
    }

    @GetMapping("/inscripciones/{id}/ficha")
    @PreAuthorize(DUENO_O_ADMINISTRATIVO)
    public FichaResponse obtener(@PathVariable("id") Long id) {
        return servicio.obtener(id);
    }

    @PutMapping("/inscripciones/{id}/ficha")
    @PreAuthorize(DUENO_O_ADMINISTRATIVO)
    public FichaResponse guardar(@PathVariable("id") Long id, @Valid @RequestBody FichaRequest solicitud) {
        return servicio.guardar(id, solicitud);
    }

    @PutMapping("/inscripciones/{id}/ficha/requisitos")
    @PreAuthorize("@permisos.esAdministrativo(authentication)")
    public FichaResponse marcarRequisitos(@PathVariable("id") Long id,
                                          @Valid @RequestBody RequisitosRequest solicitud) {
        return servicio.marcarRequisitos(id, solicitud.entregados());
    }

    @GetMapping("/inscripciones/{id}/ficha/salud")
    @PreAuthorize(DUENO_O_ADMINISTRATIVO)
    public SaludResponse obtenerSalud(@PathVariable("id") Long id) {
        return servicio.obtenerSalud(id);
    }

    @PutMapping("/inscripciones/{id}/ficha/salud")
    @PreAuthorize(DUENO_O_ADMINISTRATIVO)
    public SaludResponse guardarSalud(@PathVariable("id") Long id, @Valid @RequestBody SaludRequest solicitud,
                                      Authentication sesion) {
        return servicio.guardarSalud(id, solicitud, Permisos.idUsuario(sesion));
    }

    /** Declaracion de consumo en las ultimas 24 horas, que se pide el dia de la capacitacion. */
    @PutMapping("/inscripciones/{id}/ficha/salud/consumo")
    @PreAuthorize(DUENO_O_ADMINISTRATIVO)
    public SaludResponse declararConsumo(@PathVariable("id") Long id, @Valid @RequestBody ConsumoRequest solicitud,
                                         Authentication sesion) {
        return servicio.declararConsumo(id, solicitud, Permisos.idUsuario(sesion));
    }

    @DeleteMapping("/inscripciones/{id}/ficha/salud")
    @PreAuthorize(DUENO_O_ADMINISTRATIVO)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarSalud(@PathVariable("id") Long id, Authentication sesion) {
        servicio.eliminarSalud(id, Permisos.idUsuario(sesion));
    }
}

package com.ecm.sigre.registro.controller;

import com.ecm.sigre.registro.dto.CertificacionResponse;
import com.ecm.sigre.registro.dto.EmpresaRequest;
import com.ecm.sigre.registro.dto.EmpresaResponse;
import com.ecm.sigre.registro.dto.PaginaResponse;
import com.ecm.sigre.registro.dto.ParticipanteResponse;
import com.ecm.sigre.registro.dto.RevisionRequest;
import com.ecm.sigre.registro.dto.VerificacionRegistroRequest;
import com.ecm.sigre.registro.dto.VerificacionRegistroResponse;
import com.ecm.sigre.registro.model.EstadoCertificacion;
import com.ecm.sigre.registro.model.ProgramaFormacion;
import com.ecm.sigre.registro.service.RegistroService;
import com.ecm.sigre.seguridad.LimiteConsultaPublica;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** API del registro de certificaciones de E.C.M. */
@RestController
@RequestMapping("/api")
public class RegistroController {

    private final RegistroService servicio;
    private final LimiteConsultaPublica limite;

    public RegistroController(RegistroService servicio, LimiteConsultaPublica limite) {
        this.servicio = servicio;
        this.limite = limite;
    }

    @GetMapping("/participantes")
    @PreAuthorize("@permisos.esAdministrativo(authentication)")
    public PaginaResponse<ParticipanteResponse> participantes(
            @RequestParam(name = "buscar", defaultValue = "") String buscar,
            @RequestParam(name = "pagina", defaultValue = "0") int pagina,
            @RequestParam(name = "tamano", defaultValue = "20") int tamano) {
        return servicio.buscarParticipantes(buscar, pagina, tamano);
    }

    @GetMapping("/participantes/{id}/certificaciones")
    @PreAuthorize("@permisos.esAdministrativo(authentication)")
    public List<CertificacionResponse> deParticipante(@PathVariable("id") Long id) {
        return servicio.certificacionesDeParticipante(id);
    }

    @GetMapping("/usuarios/{idUsuario}/certificaciones")
    @PreAuthorize("@permisos.esAdministrativo(authentication) or @permisos.esElMismo(authentication, #p0)")
    public List<CertificacionResponse> deUsuario(@PathVariable("idUsuario") Long idUsuario) {
        return servicio.certificacionesDeUsuario(idUsuario);
    }

    @GetMapping("/certificaciones")
    @PreAuthorize("@permisos.esAdministrativo(authentication)")
    public PaginaResponse<CertificacionResponse> certificaciones(
            @RequestParam(name = "programa", required = false) ProgramaFormacion programa,
            @RequestParam(name = "estado", required = false) EstadoCertificacion estado,
            @RequestParam(name = "numero", required = false) String numero,
            @RequestParam(name = "pagina", defaultValue = "0") int pagina,
            @RequestParam(name = "tamano", defaultValue = "20") int tamano) {
        return servicio.buscarCertificaciones(programa, estado, numero, pagina, tamano);
    }

    @GetMapping("/certificaciones/{id}")
    @PreAuthorize("@permisos.esAdministrativo(authentication)")
    public CertificacionResponse certificacion(@PathVariable("id") Long id) {
        return servicio.certificacion(id);
    }

    @PatchMapping("/certificaciones/{id}/estado")
    @PreAuthorize("@permisos.esAdministrativo(authentication)")
    public CertificacionResponse revisar(@PathVariable("id") Long id, @Valid @RequestBody RevisionRequest solicitud) {
        return servicio.revisar(id, solicitud);
    }

    /** Publica. Es POST para que el documento no quede en la direccion ni en los historiales. */
    @PostMapping("/certificaciones/verificacion")
    public VerificacionRegistroResponse verificar(@Valid @RequestBody VerificacionRegistroRequest solicitud,
                                                  HttpServletRequest peticion) {
        return limite.consultar(peticion.getRemoteAddr(), solicitud.numeroDocumento(), () -> servicio.verificar(
                solicitud.numeroRegistro(), solicitud.numeroDocumento(), solicitud.programa()));
    }

    @GetMapping("/empresas")
    @PreAuthorize("@permisos.esAdministrativo(authentication)")
    public PaginaResponse<EmpresaResponse> empresas(
            @RequestParam(name = "buscar", defaultValue = "") String buscar,
            @RequestParam(name = "pagina", defaultValue = "0") int pagina,
            @RequestParam(name = "tamano", defaultValue = "20") int tamano) {
        return servicio.buscarEmpresas(buscar, pagina, tamano);
    }

    @PutMapping("/empresas/{id}")
    @PreAuthorize("@permisos.esAdministrativo(authentication)")
    public EmpresaResponse actualizarEmpresa(@PathVariable("id") Long id,
                                             @Valid @RequestBody EmpresaRequest solicitud) {
        return servicio.actualizarEmpresa(id, solicitud);
    }
}

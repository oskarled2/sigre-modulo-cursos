package com.ecm.sigre.usuarios.controller;

import com.ecm.sigre.registro.dto.PaginaResponse;
import com.ecm.sigre.usuarios.dto.ClaveTemporalResponse;
import com.ecm.sigre.usuarios.dto.CuentaRequest;
import com.ecm.sigre.usuarios.dto.CuentaResponse;
import com.ecm.sigre.usuarios.dto.EstadoCuentaRequest;
import com.ecm.sigre.usuarios.dto.RolCuenta;
import com.ecm.sigre.usuarios.service.CuentaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Cuentas de participantes e instructores, para el administrador y el coordinador. */
@RestController
@RequestMapping("/api/usuarios")
@PreAuthorize("@permisos.esAdministrativo(authentication)")
public class CuentaController {

    private final CuentaService servicio;

    public CuentaController(CuentaService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public PaginaResponse<CuentaResponse> buscar(
            @RequestParam(name = "rol") RolCuenta rol,
            @RequestParam(name = "buscar", defaultValue = "") String buscar,
            @RequestParam(name = "activo", required = false) Boolean activo,
            @RequestParam(name = "pagina", defaultValue = "0") int pagina,
            @RequestParam(name = "tamano", defaultValue = "20") int tamano) {
        return servicio.buscar(rol, buscar, activo, pagina, tamano);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClaveTemporalResponse crear(@Valid @RequestBody CuentaRequest solicitud) {
        return servicio.crear(solicitud);
    }

    @PutMapping("/{id}")
    public CuentaResponse actualizar(@PathVariable("id") Long id, @Valid @RequestBody CuentaRequest solicitud) {
        return servicio.actualizar(id, solicitud);
    }

    @PatchMapping("/{id}/estado")
    public CuentaResponse cambiarEstado(@PathVariable("id") Long id,
                                        @Valid @RequestBody EstadoCuentaRequest solicitud) {
        return servicio.cambiarEstado(id, solicitud.activo());
    }

    @PostMapping("/{id}/clave-temporal")
    public ClaveTemporalResponse asignarClaveTemporal(@PathVariable("id") Long id) {
        return servicio.asignarClaveTemporal(id);
    }
}

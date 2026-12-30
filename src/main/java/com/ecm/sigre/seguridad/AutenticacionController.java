package com.ecm.sigre.seguridad;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Inicio de sesion. */
@RestController
@RequestMapping("/api/auth")
public class AutenticacionController {

    private final AutenticacionService servicio;

    public AutenticacionController(AutenticacionService servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/login")
    public SesionResponse login(@Valid @RequestBody LoginRequest solicitud) {
        return servicio.iniciar(solicitud.correo(), solicitud.clave());
    }
}

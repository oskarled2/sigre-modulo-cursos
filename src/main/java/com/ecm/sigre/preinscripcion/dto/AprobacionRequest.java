package com.ecm.sigre.preinscripcion.dto;

import com.ecm.sigre.usuarios.dto.ArlDatos;
import jakarta.validation.Valid;

/** {@code arl}: cobertura que el personal comprobo en el soporte. Los cursos de alturas la exigen. */
public record AprobacionRequest(@Valid ArlDatos arl) {
}

package com.ecm.sigre.registro.dto;

import com.ecm.sigre.registro.model.Empresa;

/** Datos de una empresa. */
public record EmpresaResponse(Long id, String nombre, String nit, String representanteLegal) {

    public static EmpresaResponse desde(Empresa e) {
        return new EmpresaResponse(e.getId(), e.getNombre(), e.getNit(), e.getRepresentanteLegal());
    }
}

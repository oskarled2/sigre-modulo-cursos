package com.ecm.sigre.ficha.dto;

import com.ecm.sigre.ficha.model.FichaInscripcion;
import com.ecm.sigre.ficha.model.RegimenSalud;
import com.ecm.sigre.ficha.model.RequisitoInscripcion;
import com.ecm.sigre.registro.model.ProgramaFormacion;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Ficha sin datos de salud; {@code saludRegistrada} solo indica si existen. */
public record FichaResponse(
        Long idInscripcion, ProgramaFormacion programa, LocalDateTime fechaActualizacion,
        LocalDate fechaNacimiento, String telefono, String empresa, String cargo, String areaTrabajo, String sector,
        String nivelEducativo, Boolean leeYEscribe, RegimenSalud regimen, String arl, String eps, String afp,
        String contactoEmergencia, String telefonoEmergencia, boolean saludRegistrada, List<Requisito> requisitos) {

    /** Documento exigido y si ya se recibio. */
    public record Requisito(RequisitoInscripcion codigo, String descripcion, boolean entregado) {
    }

    public static FichaResponse desde(FichaInscripcion f, ProgramaFormacion programa, boolean saludRegistrada) {
        return new FichaResponse(f.getInscripcion().getId(), programa, f.getFechaActualizacion(),
                f.getFechaNacimiento(), f.getTelefono(), f.getEmpresa(), f.getCargo(), f.getAreaTrabajo(),
                f.getSector(), f.getNivelEducativo(), f.getLeeYEscribe(), f.getRegimen(), f.getArl(), f.getEps(),
                f.getAfp(), f.getContactoEmergencia(), f.getTelefonoEmergencia(), saludRegistrada,
                RequisitoInscripcion.de(programa).stream()
                        .map(r -> new Requisito(r, r.getDescripcion(), f.getRequisitosEntregados().contains(r)))
                        .toList());
    }
}

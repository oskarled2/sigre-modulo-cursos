package com.ecm.sigre.ficha.dto;

import com.ecm.sigre.ficha.model.FichaSalud;
import com.ecm.sigre.ficha.model.MedioAutorizacion;

import java.time.LocalDateTime;

/** Datos de salud con la constancia de la autorizacion. */
public record SaludResponse(
        String grupoSanguineo, String factorRh, Boolean tieneAlergias, String alergias, Boolean tomaMedicamentos,
        String medicamentos, String lesionesRecientes, String enfermedadesActuales, Boolean examenMedicoApto,
        Boolean consumioAlcohol24h, Boolean consumioSustancias24h, MedioAutorizacion medioAutorizacion,
        String versionAutorizacion, LocalDateTime fechaAutorizacion, LocalDateTime fechaRegistro) {

    public static SaludResponse desde(FichaSalud s) {
        return new SaludResponse(s.getGrupoSanguineo(), s.getFactorRh(), s.getTieneAlergias(), s.getAlergias(),
                s.getTomaMedicamentos(), s.getMedicamentos(), s.getLesionesRecientes(), s.getEnfermedadesActuales(),
                s.getExamenMedicoApto(), s.getConsumioAlcohol24h(), s.getConsumioSustancias24h(),
                s.getMedioAutorizacion(), s.getVersionAutorizacion(), s.getFechaAutorizacion(),
                s.getFechaRegistro());
    }
}

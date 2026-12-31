package com.ecm.sigre.ficha.dto;

import com.ecm.sigre.ficha.model.DatosSalud;
import com.ecm.sigre.ficha.model.EstadoDeclaracion;
import com.ecm.sigre.ficha.model.FichaSalud;
import com.ecm.sigre.ficha.model.MedioAutorizacion;

import java.time.LocalDateTime;

/** Datos de salud con la constancia de la autorizacion. */
public record SaludResponse(
        String grupoSanguineo, String factorRh, Boolean tieneAlergias, String alergias, Boolean tomaMedicamentos,
        String medicamentos, String lesionesRecientes, String enfermedadesActuales, Boolean examenMedicoApto,
        Boolean consumioAlcohol24h, Boolean consumioSustancias24h, LocalDateTime fechaDeclaracion,
        Boolean declaradoPorPersonal, EstadoDeclaracion estadoDeclaracion, MedioAutorizacion medioAutorizacion,
        String versionAutorizacion, LocalDateTime fechaAutorizacion, LocalDateTime fechaRegistro) {

    public static SaludResponse desde(FichaSalud s, DatosSalud d, LocalDateTime ahora) {
        return new SaludResponse(d.grupoSanguineo(), d.factorRh(), d.tieneAlergias(), d.alergias(),
                d.tomaMedicamentos(), d.medicamentos(), d.lesionesRecientes(), d.enfermedadesActuales(),
                d.examenMedicoApto(), d.consumioAlcohol24h(), d.consumioSustancias24h(),
                d.fechaDeclaracion(), d.declaradoPorPersonal(), d.estadoDeclaracion(ahora),
                s.getMedioAutorizacion(), s.getVersionAutorizacion(), s.getFechaAutorizacion(),
                s.getFechaRegistro());
    }
}

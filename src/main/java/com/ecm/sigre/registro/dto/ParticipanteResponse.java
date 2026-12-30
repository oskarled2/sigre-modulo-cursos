package com.ecm.sigre.registro.dto;

import com.ecm.sigre.registro.model.Participante;
import com.ecm.sigre.usuarios.model.TipoDocumento;

import java.time.LocalDate;

/** Datos de una persona del directorio. */
public record ParticipanteResponse(Long id, TipoDocumento tipoDocumento, String numeroDocumento, String nombreCompleto,
                                   String genero, String paisNacimiento, LocalDate fechaNacimiento,
                                   String nivelEducativo) {

    public static ParticipanteResponse desde(Participante p) {
        return new ParticipanteResponse(p.getId(), p.getTipoDocumento(), p.getNumeroDocumento(), p.nombreCompleto(),
                p.getGenero(), p.getPaisNacimiento(), p.getFechaNacimiento(), p.getNivelEducativo());
    }
}

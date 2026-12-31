package com.ecm.sigre.ficha.dto;

import com.ecm.sigre.ficha.model.FichaInscripcion;
import com.ecm.sigre.ficha.model.RegimenSalud;
import com.ecm.sigre.ficha.model.RequisitoInscripcion;
import com.ecm.sigre.registro.model.ProgramaFormacion;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Ficha sin datos de salud; {@code saludRegistrada} solo indica si existen. */
public record FichaResponse(
        Long idInscripcion, ProgramaFormacion programa, LocalDateTime fechaActualizacion,
        LocalDate fechaNacimiento, String telefono, String empresa, String cargo, String areaTrabajo, String sector,
        String nivelEducativo, Boolean leeYEscribe, RegimenSalud regimen, String arl, String eps, String afp,
        String contactoEmergencia, String telefonoEmergencia, boolean saludRegistrada, List<Requisito> requisitos) {

    /** Documento exigido, si ya se recibio y el archivo cargado, o null. {@code salud}: contiene datos de salud. */
    public record Requisito(RequisitoInscripcion codigo, String descripcion, boolean entregado, boolean salud,
                            DocumentoResponse documento) {
    }

    public static FichaResponse desde(FichaInscripcion f, ProgramaFormacion programa, boolean saludRegistrada,
                                      List<DocumentoResponse> documentos) {
        Map<RequisitoInscripcion, DocumentoResponse> porRequisito = documentos.stream()
                .collect(Collectors.toMap(DocumentoResponse::requisito, Function.identity()));
        return new FichaResponse(f.getInscripcion().getId(), programa, f.getFechaActualizacion(),
                f.getFechaNacimiento(), f.getTelefono(), f.getEmpresa(), f.getCargo(), f.getAreaTrabajo(),
                f.getSector(), f.getNivelEducativo(), f.getLeeYEscribe(), f.getRegimen(), f.getArl(), f.getEps(),
                f.getAfp(), f.getContactoEmergencia(), f.getTelefonoEmergencia(), saludRegistrada,
                RequisitoInscripcion.de(programa).stream()
                        .map(r -> new Requisito(r, r.getDescripcion(), f.getRequisitosEntregados().contains(r),
                                r.esDeSalud(), porRequisito.get(r)))
                        .toList());
    }
}

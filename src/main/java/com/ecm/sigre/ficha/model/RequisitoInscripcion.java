package com.ecm.sigre.ficha.model;

import static com.ecm.sigre.registro.model.ProgramaFormacion.ALTURAS;
import static com.ecm.sigre.registro.model.ProgramaFormacion.CONFINADOS;

import com.ecm.sigre.registro.model.ProgramaFormacion;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Documentos que piden los formatos ECM-HSQ-FR06 (alturas) y ECM-HSQ-FR016 (espacios confinados). */
public enum RequisitoInscripcion {
    DOCUMENTO_IDENTIDAD("Fotocopia de la cédula", ALTURAS, CONFINADOS),
    SEGURIDAD_SOCIAL("Soporte vigente de seguridad social", ALTURAS, CONFINADOS),
    APTITUD_MEDICA_ALTURAS("Certificado médico ocupacional de aptitud, vigencia de 1 año", ALTURAS),
    APTITUD_MEDICA_CONFINADOS("Certificado médico de aptitud en espacios confinados", CONFINADOS),
    COMPETENCIA_LABORAL("Certificado de competencia laboral, nivel avanzado o autorizado", ALTURAS, CONFINADOS),
    CURSO_ALTURAS_VIGENTE("Copia del curso de alturas vigente", ALTURAS),
    CURSO_SG_SST("Certificado del curso de SG-SST de 50 o 20 horas", ALTURAS),
    ENTRANTE_Y_VIGIA("Certificado de entrante y vigía (aplica para supervisor)", CONFINADOS),
    ALTURAS_AUTORIZADO("Certificado de alturas nivel autorizado vigente (entrante, vigía y supervisor)", CONFINADOS),
    LECTOESCRITURA("Competencia de lectoescritura", ALTURAS, CONFINADOS);

    private final String descripcion;
    private final Set<ProgramaFormacion> programas;

    RequisitoInscripcion(String descripcion, ProgramaFormacion... programas) {
        this.descripcion = descripcion;
        this.programas = Set.of(programas);
    }

    /** Los certificados medicos son datos de salud: exigen la autorizacion y se borran si el participante la retira. */
    public boolean esDeSalud() {
        return this == APTITUD_MEDICA_ALTURAS || this == APTITUD_MEDICA_CONFINADOS;
    }

    public String getDescripcion() {
        return descripcion;
    }

    /** Requisitos del formato de un programa; ninguno si el curso no tiene programa. */
    public static List<RequisitoInscripcion> de(ProgramaFormacion programa) {
        return programa == null ? List.of()
                : Arrays.stream(values()).filter(r -> r.programas.contains(programa)).toList();
    }
}

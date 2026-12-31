package com.ecm.sigre.ficha.model;

/**
 * Texto que el participante acepta antes de entregar datos de salud. Si cambia el texto debe cambiar la version,
 * para saber que acepto cada persona. E.C.M. debe aprobarlo antes de usarlo con participantes.
 */
public record AutorizacionSalud(String version, String texto) {

    public static final AutorizacionSalud VIGENTE = new AutorizacionSalud("2026-12", """
            Autorizo a E.C.M. TRAINING CENTER HSEQ S.A.S. a usar los datos de salud de esta ficha únicamente para \
            verificar que puedo realizar la formación de forma segura y para atenderme en una emergencia. \
            Sé que son datos sensibles, que no estoy obligado a entregarlos y que solo los verán la administración \
            y la coordinación de E.C.M. Puedo consultarlos, corregirlos o pedir que se eliminen en cualquier \
            momento (Ley 1581 de 2012).""");
}

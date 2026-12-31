package com.ecm.sigre.preinscripcion.model;

/**
 * Texto que acepta quien se preinscribe. Si cambia el texto debe cambiar la version, para saber que acepto cada
 * persona. E.C.M. debe aprobarlo antes de usarlo con participantes.
 */
public record AutorizacionDatos(String version, String texto) {

    public static final AutorizacionDatos VIGENTE = new AutorizacionDatos("2026-12", """
            Autorizo a E.C.M. TRAINING CENTER HSEQ S.A.S. a usar los datos de este formulario para revisar mi \
            solicitud, inscribirme en la formación, expedir mis certificados y hacer los reportes que exige la ley. \
            Tengo permiso para dar los datos de mi contacto de emergencia. Puedo consultar, corregir o pedir que se \
            eliminen mis datos comunicándome con E.C.M. (Ley 1581 de 2012).""");
}

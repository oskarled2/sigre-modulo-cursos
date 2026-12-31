package com.ecm.sigre.ficha.dto;

import com.ecm.sigre.ficha.model.TipoArchivo;

/** Archivo ya descifrado, listo para entregar. */
public record ArchivoDescargado(String nombre, TipoArchivo tipo, byte[] contenido) {
}

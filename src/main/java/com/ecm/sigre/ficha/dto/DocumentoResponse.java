package com.ecm.sigre.ficha.dto;

import com.ecm.sigre.ficha.model.EstadoDocumento;
import com.ecm.sigre.ficha.model.RequisitoInscripcion;
import com.ecm.sigre.ficha.model.TipoArchivo;

import java.time.LocalDateTime;

/** Datos de un documento cargado, sin el archivo. */
public record DocumentoResponse(Long id, RequisitoInscripcion requisito, TipoArchivo tipo, int tamano,
                                LocalDateTime fechaCarga, EstadoDocumento estado, String motivo) {
}

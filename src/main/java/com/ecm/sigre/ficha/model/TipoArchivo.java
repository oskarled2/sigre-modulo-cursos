package com.ecm.sigre.ficha.model;

import java.util.Arrays;
import java.util.Optional;

/** Formatos que se aceptan. Se reconocen por su contenido: el nombre y el tipo que declara el navegador no bastan. */
public enum TipoArchivo {
    PDF("application/pdf", "pdf", 0x25, 0x50, 0x44, 0x46, 0x2D),
    JPG("image/jpeg", "jpg", 0xFF, 0xD8, 0xFF),
    PNG("image/png", "png", 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A);

    private final String mime;
    private final String extension;
    private final int[] firma;

    TipoArchivo(String mime, String extension, int... firma) {
        this.mime = mime;
        this.extension = extension;
        this.firma = firma;
    }

    public String getMime() {
        return mime;
    }

    public String getExtension() {
        return extension;
    }

    public static Optional<TipoArchivo> de(byte[] contenido) {
        return Arrays.stream(values()).filter(t -> t.empiezaIgual(contenido)).findFirst();
    }

    private boolean empiezaIgual(byte[] contenido) {
        if (contenido.length < firma.length) {
            return false;
        }
        for (int i = 0; i < firma.length; i++) {
            if ((contenido[i] & 0xFF) != firma[i]) {
                return false;
            }
        }
        return true;
    }
}

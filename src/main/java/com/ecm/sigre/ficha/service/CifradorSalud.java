package com.ecm.sigre.ficha.service;

import com.ecm.sigre.ficha.model.DatosSalud;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Cifra los datos de salud con AES-256-GCM, que ademas detecta si el texto cifrado fue alterado. Cada texto queda
 * atado a su ficha: copiarlo a la ficha de otra persona impide leerlo.
 */
@Component
public class CifradorSalud {

    /** Identifica el formato, por si cambia el algoritmo o la llave. */
    private static final String VERSION = "1:";
    private static final String ALGORITMO = "AES/GCM/NoPadding";
    private static final int BYTES_LLAVE = 32;
    private static final int BYTES_VECTOR = 12;
    private static final int BITS_ETIQUETA = 128;

    private final SecretKey llave;
    private final ObjectMapper json;
    private final SecureRandom azar = new SecureRandom();

    public CifradorSalud(@Value("${sigre.salud.llave:}") String llaveBase64,
                         @Value("${sigre.datos-demo:false}") boolean desarrollo, ObjectMapper json) {
        this.llave = new SecretKeySpec(leerLlave(llaveBase64.trim(), desarrollo), "AES");
        this.json = json;
    }

    public String cifrar(Long idFicha, DatosSalud datos) {
        try {
            byte[] vector = new byte[BYTES_VECTOR];
            azar.nextBytes(vector);
            byte[] cifrado = cifrador(Cipher.ENCRYPT_MODE, vector, idFicha).doFinal(json.writeValueAsBytes(datos));
            return VERSION + Base64.getEncoder().encodeToString(
                    ByteBuffer.allocate(vector.length + cifrado.length).put(vector).put(cifrado).array());
        } catch (GeneralSecurityException | IOException ex) {
            throw new IllegalStateException("No se pudieron cifrar los datos de salud", ex);
        }
    }

    /**
     * Descifra los datos de una ficha.
     *
     * @throws IllegalStateException si la llave no es la que se uso al guardar o el texto fue alterado
     */
    public DatosSalud descifrar(Long idFicha, String texto) {
        try {
            if (!texto.startsWith(VERSION)) {
                throw new GeneralSecurityException("Formato desconocido");
            }
            ByteBuffer contenido = ByteBuffer.wrap(Base64.getDecoder().decode(texto.substring(VERSION.length())));
            byte[] vector = new byte[BYTES_VECTOR];
            contenido.get(vector);
            byte[] cifrado = new byte[contenido.remaining()];
            contenido.get(cifrado);
            return json.readValue(cifrador(Cipher.DECRYPT_MODE, vector, idFicha).doFinal(cifrado), DatosSalud.class);
        } catch (GeneralSecurityException | IOException | RuntimeException ex) {
            // Sin la causa: podria llevar parte del contenido a los registros
            throw new IllegalStateException("No se pueden leer los datos de salud de la ficha " + idFicha
                    + ": la llave no corresponde o fueron alterados");
        }
    }

    private Cipher cifrador(int modo, byte[] vector, Long idFicha) throws GeneralSecurityException {
        Cipher cifrador = Cipher.getInstance(ALGORITMO);
        cifrador.init(modo, llave, new GCMParameterSpec(BITS_ETIQUETA, vector));
        cifrador.updateAAD(("ficha:" + idFicha).getBytes(StandardCharsets.UTF_8));
        return cifrador;
    }

    private static byte[] leerLlave(String base64, boolean desarrollo) {
        if (base64.isEmpty() && desarrollo) {
            byte[] temporal = new byte[BYTES_LLAVE];
            new SecureRandom().nextBytes(temporal);
            return temporal;
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(base64);
            if (bytes.length == BYTES_LLAVE) {
                return bytes;
            }
        } catch (IllegalArgumentException ex) {
            // Se informa abajo, sin mostrar la llave
        }
        throw new IllegalStateException(
                "Define SIGRE_SALUD_LLAVE con 32 bytes aleatorios en Base64 (openssl rand -base64 32)");
    }
}

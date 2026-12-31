package com.ecm.sigre.ficha.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.ecm.sigre.ficha.model.DatosSalud;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;
import java.util.Base64;

/** Cifrado de los datos de salud, con llaves y datos ficticios. */
class CifradorSaludTest {

    private static final DatosSalud DATOS = new DatosSalud("O", "+", true, "Penicilina y maní", false, null, null,
            null, true, false, false, LocalDateTime.of(2026, 12, 30, 7, 15), false);

    private static CifradorSalud conLlave(int relleno) {
        byte[] llave = new byte[32];
        java.util.Arrays.fill(llave, (byte) relleno);
        return new CifradorSalud(Base64.getEncoder().encodeToString(llave), false,
                new ObjectMapper().findAndRegisterModules());
    }

    @Test
    void debeRecuperarLosDatosAunConOtraInstancia() {
        assertEquals(DATOS, conLlave(1).descifrar(7L, conLlave(1).cifrar(7L, DATOS)));
    }

    @Test
    void elTextoNoDebeMostrarLosDatosNiRepetirse() {
        CifradorSalud c = conLlave(1);
        String texto = c.cifrar(7L, DATOS);
        String decodificado = new String(Base64.getDecoder().decode(texto.substring(2)),
                java.nio.charset.StandardCharsets.ISO_8859_1);
        assertFalse(decodificado.contains("Penicilina") || decodificado.contains("alergias"));
        assertNotEquals(texto, c.cifrar(7L, DATOS));
    }

    @Test
    void noDebeLeerseConOtraLlaveNiEnLaFichaDeOtraPersona() {
        String texto = conLlave(1).cifrar(7L, DATOS);
        assertThrows(IllegalStateException.class, () -> conLlave(2).descifrar(7L, texto));
        assertThrows(IllegalStateException.class, () -> conLlave(1).descifrar(8L, texto));
    }

    @Test
    void debeDetectarUnTextoAlterado() {
        CifradorSalud c = conLlave(1);
        byte[] bytes = Base64.getDecoder().decode(c.cifrar(7L, DATOS).substring(2));
        bytes[bytes.length - 20] ^= 1;
        String alterado = "1:" + Base64.getEncoder().encodeToString(bytes);
        for (String texto : new String[]{alterado, "1:", "1:abc", "", "sin formato"}) {
            assertThrows(IllegalStateException.class, () -> c.descifrar(7L, texto));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "corta", "AAAAAAAAAAAAAAAAAAAAAA==", "esto no es base64!"})
    void conDatosRealesDebeExigirUnaLlaveValida(String llave) {
        assertThrows(IllegalStateException.class, () -> new CifradorSalud(llave, false, new ObjectMapper()));
    }
}

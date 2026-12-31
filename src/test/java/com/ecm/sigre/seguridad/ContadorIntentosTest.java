package com.ecm.sigre.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.stream.IntStream;

/** Conteo de intentos: tope, ventana y limite de memoria. */
class ContadorIntentosTest {

    private Instant ahora = Instant.parse("2026-01-01T08:00:00Z");
    private final Clock reloj = new Clock() {
        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora;
        }
    };

    private ContadorIntentos contador(int capacidad) {
        return new ContadorIntentos(3, capacidad, Duration.ofMinutes(15), reloj);
    }

    @Test
    void debeBloquearAlLlegarAlMaximoYLiberarAlPasarLaVentana() {
        ContadorIntentos c = contador(10);
        for (int i = 0; i < 3; i++) {
            assertTrue(c.intentar("a"));
        }
        assertFalse(c.intentar("a"));
        ahora = ahora.plus(Duration.ofMinutes(16));
        assertTrue(c.intentar("a"));
        assertEquals(1, c.tamano());
    }

    @Test
    void llenarLaMemoriaNoDebeBorrarUnBloqueoVigente() {
        ContadorIntentos c = contador(100);
        for (int i = 0; i < 3; i++) {
            c.intentar("bloqueada");
        }
        for (int i = 0; i < 5_000; i++) {
            c.intentar("correo" + i);
        }
        assertEquals(101, c.tamano());
        assertFalse(c.intentar("bloqueada"));
    }

    @Test
    void unIntentoDevueltoNoDebeContar() {
        ContadorIntentos c = contador(10);
        for (int i = 0; i < 10; i++) {
            assertTrue(c.intentar("a"));
            c.devolver("a");
        }
        assertEquals(0, c.tamano());
    }

    @Test
    void losIntentosSimultaneosNoDebenPasarDelMaximo() {
        ContadorIntentos c = contador(10);
        long aceptados = IntStream.range(0, 2_000).parallel().filter(i -> c.intentar("a")).count();
        assertEquals(3, aceptados);
    }
}

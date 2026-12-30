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
        c.sumar("a");
        c.sumar("a");
        assertFalse(c.alcanzoElMaximo("a"));
        c.sumar("a");
        assertTrue(c.alcanzoElMaximo("a"));
        ahora = ahora.plus(Duration.ofMinutes(16));
        assertFalse(c.alcanzoElMaximo("a"));
        c.sumar("a");
        assertFalse(c.alcanzoElMaximo("a"));
    }

    @Test
    void muchasClavesDistintasNoDebenPasarDeLaCapacidad() {
        ContadorIntentos c = contador(100);
        for (int i = 0; i < 5_000; i++) {
            c.sumar("correo" + i);
        }
        assertEquals(100, c.tamano());
    }

    @Test
    void lasCuentasVencidasDebenSalirDeLaMemoria() {
        ContadorIntentos c = contador(100);
        c.sumar("a");
        c.sumar("b");
        ahora = ahora.plus(Duration.ofMinutes(16));
        c.sumar("c");
        assertEquals(1, c.tamano());
    }
}

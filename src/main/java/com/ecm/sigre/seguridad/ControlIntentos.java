package com.ecm.sigre.seguridad;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;

/** Bloquea por 15 minutos el inicio de sesion de un correo tras 5 claves incorrectas. */
@Component
public class ControlIntentos {

    private final ContadorIntentos fallos;

    public ControlIntentos(Clock reloj) {
        this.fallos = new ContadorIntentos(5, 100_000, Duration.ofMinutes(15), reloj);
    }

    /** Cuenta el intento antes de revisar la clave; devuelve false si el correo esta bloqueado. */
    public boolean intentar(String correo) {
        return fallos.intentar(correo);
    }

    /** Olvida los intentos cuando la clave es correcta. */
    public void limpiar(String correo) {
        fallos.limpiar(correo);
    }
}

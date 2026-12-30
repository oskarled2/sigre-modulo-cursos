package com.ecm.sigre.seguridad;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;

/** Bloquea por 15 minutos el inicio de sesion o el cambio de clave tras 5 claves incorrectas. */
@Component
public class ControlIntentos {

    private final ContadorIntentos fallos;

    public ControlIntentos(Clock reloj) {
        this.fallos = new ContadorIntentos(5, 100_000, Duration.ofMinutes(15), reloj);
    }

    /** Llave para contar los intentos de cambiar la clave de una cuenta. */
    public static String cambioDeClave(Long idUsuario) {
        return "cambio:" + idUsuario;
    }

    /** Cuenta el intento antes de revisar la clave; devuelve false si la llave esta bloqueada. */
    public boolean intentar(String llave) {
        return fallos.intentar(llave);
    }

    /** Olvida los intentos cuando la clave es correcta. */
    public void limpiar(String llave) {
        fallos.limpiar(llave);
    }
}

package com.ecm.sigre.seguridad;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Bloquea por 15 minutos el inicio de sesion de un correo tras 5 claves incorrectas. */
@Component
public class ControlIntentos {

    private static final int MAXIMO = 5;
    private static final int CORREOS_EN_MEMORIA = 10_000;
    private static final Duration BLOQUEO = Duration.ofMinutes(15);

    private record Fallos(int cantidad, Instant ultimo) {
    }

    private final Map<String, Fallos> fallos = new ConcurrentHashMap<>();
    private final Clock reloj;

    public ControlIntentos(Clock reloj) {
        this.reloj = reloj;
    }

    public boolean estaBloqueado(String correo) {
        Fallos f = fallos.get(correo);
        return f != null && f.cantidad() >= MAXIMO && !vencio(f);
    }

    public void registrarFallo(String correo) {
        if (fallos.size() >= CORREOS_EN_MEMORIA) {
            fallos.values().removeIf(this::vencio);
        }
        fallos.merge(correo, new Fallos(1, reloj.instant()), (anterior, nuevo) ->
                vencio(anterior) ? nuevo : new Fallos(anterior.cantidad() + 1, nuevo.ultimo()));
    }

    public void limpiar(String correo) {
        fallos.remove(correo);
    }

    private boolean vencio(Fallos f) {
        return f.ultimo().plus(BLOQUEO).isBefore(reloj.instant());
    }
}

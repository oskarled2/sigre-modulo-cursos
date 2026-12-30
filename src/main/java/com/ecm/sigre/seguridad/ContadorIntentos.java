package com.ecm.sigre.seguridad;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cuenta intentos por clave en memoria. Una cuenta se olvida cuando pasa la ventana sin intentos nuevos, y al
 * llegar a la capacidad se descarta la mas antigua para que nadie pueda agotar la memoria.
 */
class ContadorIntentos {

    private record Cuenta(int cantidad, Instant ultimo) {
    }

    /** Ordenado del intento mas antiguo al mas reciente. */
    private final Map<String, Cuenta> cuentas = new LinkedHashMap<>();
    private final int maximo;
    private final int capacidad;
    private final Duration ventana;
    private final Clock reloj;

    ContadorIntentos(int maximo, int capacidad, Duration ventana, Clock reloj) {
        this.maximo = maximo;
        this.capacidad = capacidad;
        this.ventana = ventana;
        this.reloj = reloj;
    }

    synchronized boolean alcanzoElMaximo(String clave) {
        Cuenta c = cuentas.get(clave);
        return c != null && c.cantidad() >= maximo && !vencio(c);
    }

    synchronized void sumar(String clave) {
        Cuenta anterior = cuentas.remove(clave);
        int cantidad = anterior == null || vencio(anterior) ? 1 : anterior.cantidad() + 1;
        Iterator<Cuenta> antiguas = cuentas.values().iterator();
        while (antiguas.hasNext() && (vencio(antiguas.next()) || cuentas.size() >= capacidad)) {
            antiguas.remove();
        }
        cuentas.put(clave, new Cuenta(cantidad, reloj.instant()));
    }

    synchronized void limpiar(String clave) {
        cuentas.remove(clave);
    }

    synchronized int tamano() {
        return cuentas.size();
    }

    private boolean vencio(Cuenta c) {
        return c.ultimo().plus(ventana).isBefore(reloj.instant());
    }
}

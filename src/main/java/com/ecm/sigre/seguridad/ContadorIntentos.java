package com.ecm.sigre.seguridad;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cuenta intentos por clave en memoria. Una cuenta se olvida cuando pasa la ventana. Las bloqueadas se guardan
 * aparte: llenar la memoria con claves nuevas descarta cuentas en curso, no bloqueos vigentes.
 */
class ContadorIntentos {

    private record Cuenta(int cantidad, Instant ultimo) {
    }

    /** Los dos mapas estan ordenados del intento mas antiguo al mas reciente. */
    private final Map<String, Cuenta> enCurso = new LinkedHashMap<>();
    private final Map<String, Cuenta> bloqueadas = new LinkedHashMap<>();
    private final int maximo;
    private final int capacidad;
    private final Duration ventana;
    private final Clock reloj;

    /** La capacidad es el tope de cada mapa. */
    ContadorIntentos(int maximo, int capacidad, Duration ventana, Clock reloj) {
        this.maximo = maximo;
        this.capacidad = capacidad;
        this.ventana = ventana;
        this.reloj = reloj;
    }

    /** Revisa y cuenta en un solo paso; devuelve false si la clave ya agoto sus intentos. */
    synchronized boolean intentar(String clave) {
        quitarVencidas(enCurso);
        quitarVencidas(bloqueadas);
        if (bloqueadas.containsKey(clave)) {
            return false;
        }
        Cuenta anterior = enCurso.remove(clave);
        int cantidad = anterior == null ? 1 : anterior.cantidad() + 1;
        guardar(cantidad >= maximo ? bloqueadas : enCurso, clave, cantidad);
        return true;
    }

    /** Descuenta un intento que al final no debia contar. */
    synchronized void devolver(String clave) {
        Cuenta c = bloqueadas.containsKey(clave) ? bloqueadas.remove(clave) : enCurso.remove(clave);
        if (c != null && c.cantidad() > 1) {
            guardar(enCurso, clave, c.cantidad() - 1);
        }
    }

    synchronized void limpiar(String clave) {
        enCurso.remove(clave);
        bloqueadas.remove(clave);
    }

    synchronized int tamano() {
        return enCurso.size() + bloqueadas.size();
    }

    private void guardar(Map<String, Cuenta> cuentas, String clave, int cantidad) {
        if (cuentas.size() >= capacidad) {
            cuentas.remove(cuentas.keySet().iterator().next());
        }
        cuentas.put(clave, new Cuenta(cantidad, reloj.instant()));
    }

    private void quitarVencidas(Map<String, Cuenta> cuentas) {
        Instant limite = reloj.instant().minus(ventana);
        Iterator<Cuenta> antiguas = cuentas.values().iterator();
        while (antiguas.hasNext() && antiguas.next().ultimo().isBefore(limite)) {
            antiguas.remove();
        }
    }
}

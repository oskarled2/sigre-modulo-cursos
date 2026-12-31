package com.ecm.sigre.seguridad;

import com.ecm.sigre.common.exception.RecursoNoEncontradoException;
import com.ecm.sigre.common.exception.ReglaNegocioException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.function.Supplier;

/** Frena a quien prueba numeros o documentos en las verificaciones publicas. */
@Component
public class LimiteConsultaPublica {

    static final int CONSULTAS_POR_ORIGEN = 30;
    static final int FALLOS_POR_DOCUMENTO = 10;
    /** Alcanza para que un grupo completo se preinscriba desde la misma red. */
    static final int ENVIOS_POR_ORIGEN = 40;
    private static final int CAPACIDAD = 100_000;
    private static final Duration VENTANA = Duration.ofMinutes(15);

    private final ContadorIntentos origenes;
    private final ContadorIntentos documentos;
    private final ContadorIntentos envios;

    public LimiteConsultaPublica(Clock reloj) {
        this.origenes = new ContadorIntentos(CONSULTAS_POR_ORIGEN, CAPACIDAD, VENTANA, reloj);
        this.documentos = new ContadorIntentos(FALLOS_POR_DOCUMENTO, CAPACIDAD, VENTANA, reloj);
        this.envios = new ContadorIntentos(ENVIOS_POR_ORIGEN, CAPACIDAD, VENTANA, reloj);
    }

    /** Cuenta la consulta de una direccion IP y la rechaza si ya hizo demasiadas. */
    public <T> T consultar(String origen, Supplier<T> consulta) {
        exigir(origenes, origen);
        return consulta.get();
    }

    /** Ademas del origen, limita los intentos fallidos contra un mismo documento. */
    public <T> T consultar(String origen, String documento, Supplier<T> consulta) {
        String llave = documento.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        exigir(documentos, llave);
        boolean fallo = false;
        try {
            return consultar(origen, consulta);
        } catch (RecursoNoEncontradoException ex) {
            fallo = true;
            throw ex;
        } finally {
            if (!fallo) {
                documentos.devolver(llave);
            }
        }
    }

    /** Cuenta un formulario enviado sin sesion desde una direccion IP. */
    public void contarEnvio(String origen) {
        exigir(envios, origen);
    }

    private static void exigir(ContadorIntentos contador, String clave) {
        if (!contador.intentar(clave)) {
            throw new ReglaNegocioException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos. Espera 15 minutos");
        }
    }
}

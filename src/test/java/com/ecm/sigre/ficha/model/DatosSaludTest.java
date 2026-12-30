package com.ecm.sigre.ficha.model;

import static com.ecm.sigre.ficha.model.EstadoDeclaracion.ADMITIDO;
import static com.ecm.sigre.ficha.model.EstadoDeclaracion.NO_ADMITIDO;
import static com.ecm.sigre.ficha.model.EstadoDeclaracion.PENDIENTE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

/** Cuanto tiempo vale la declaracion de consumo. */
class DatosSaludTest {

    private static final LocalDateTime TARDE = LocalDateTime.of(2026, 12, 29, 18, 0);

    private static DatosSalud declaracion(Boolean alcohol, Boolean sustancias, LocalDateTime fecha) {
        return new DatosSalud(null, null, null, null, null, null, null, null, null, alcohol, sustancias, fecha, false);
    }

    @Test
    void declararConsumoDebeImpedirElIngresoDurante24Horas() {
        for (DatosSalud d : new DatosSalud[]{declaracion(true, false, TARDE), declaracion(false, true, TARDE)}) {
            assertEquals(NO_ADMITIDO, d.estadoDeclaracion(TARDE));
            assertEquals(NO_ADMITIDO, d.estadoDeclaracion(TARDE.plusHours(24).minusSeconds(1)));
            assertEquals(PENDIENTE, d.estadoDeclaracion(TARDE.plusHours(24)));
        }
    }

    @Test
    void declararQueNoConsumioSoloDebeServirEseDia() {
        DatosSalud d = declaracion(false, false, TARDE);
        assertEquals(ADMITIDO, d.estadoDeclaracion(TARDE.plusHours(1)));
        assertEquals(PENDIENTE, d.estadoDeclaracion(TARDE.plusHours(14)));
    }

    @Test
    void lasRespuestasAnterioresSinFechaNoDebenContar() {
        assertEquals(PENDIENTE, declaracion(null, null, null).estadoDeclaracion(TARDE));
        assertEquals(PENDIENTE, declaracion(true, false, null).estadoDeclaracion(TARDE));
        assertEquals(PENDIENTE, declaracion(false, false, null).estadoDeclaracion(TARDE));
    }
}

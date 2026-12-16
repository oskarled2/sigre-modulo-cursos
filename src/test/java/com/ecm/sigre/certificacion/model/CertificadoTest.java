package com.ecm.sigre.certificacion.model;

import com.ecm.sigre.cursos.model.CursoEvento;
import com.ecm.sigre.cursos.model.Inscripcion;
import com.ecm.sigre.usuarios.model.Rol;
import com.ecm.sigre.usuarios.model.TipoDocumento;
import com.ecm.sigre.usuarios.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del certificado: vigencia y deteccion de alteraciones con el hash SHA-256.
 */
class CertificadoTest {

    private Certificado emitir(String nombreCurso) {
        CursoEvento curso = new CursoEvento();
        curso.setNombre(nombreCurso);
        curso.setDuracionHoras(16);
        curso.setFechaInicio(LocalDateTime.of(2026, 8, 3, 8, 0));
        curso.setFechaFin(LocalDateTime.of(2026, 8, 4, 17, 0));
        Usuario usuario = new Usuario(TipoDocumento.CC, "1", "Maria", "Perez", "m@correo.com", "h", new Rol(Rol.ASISTENTE));
        ReflectionTestUtils.setField(usuario, "id", 3L);
        Inscripcion inscripcion = new Inscripcion();
        inscripcion.setUsuario(usuario);
        inscripcion.setCursoEvento(curso);
        inscripcion.calificar(new BigDecimal("9.2"), new BigDecimal("9.6"));
        return new Certificado(inscripcion, "CERT-TSA-2026-000892", LocalDate.of(2026, 8, 7));
    }

    @Test
    void elReentrenamientoVence12MesesDespues() {
        assertEquals(LocalDate.of(2027, 8, 7), emitir("Reentrenamiento en Trabajo Seguro en Alturas").getFechaVencimiento());
        assertEquals(LocalDate.of(2028, 2, 7), emitir("Coordinador de Trabajo en Alturas").getFechaVencimiento());
    }

    @Test
    void elHashDetectaUnaNotaAlterada() {
        Certificado c = emitir("Coordinador de Trabajo en Alturas");
        assertTrue(c.esIntegro());

        c.alterarNotaParaPruebas(BigDecimal.TEN);

        assertFalse(c.esIntegro());
    }

    @Test
    void elContenidoFirmadoCoincideConElDelFrontend() {
        // Mismo formato que contenidoFirmado() en src/app/models/reglas.ts
        assertEquals("CERT-TSA-2026-000892|3|Maria Perez|Coordinador de Trabajo en Alturas|16|9.40|2026-08-07|2028-02-07",
                emitir("Coordinador de Trabajo en Alturas").contenidoFirmado());
    }
}

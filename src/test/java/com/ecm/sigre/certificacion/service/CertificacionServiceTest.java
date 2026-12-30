package com.ecm.sigre.certificacion.service;

import com.ecm.sigre.certificacion.dto.VerificacionResponse;
import com.ecm.sigre.certificacion.model.Certificado;
import com.ecm.sigre.certificacion.repository.CertificadoRepository;
import com.ecm.sigre.common.exception.RecursoNoEncontradoException;
import com.ecm.sigre.common.exception.ReglaNegocioException;
import com.ecm.sigre.cursos.dto.InscripcionResponse;
import com.ecm.sigre.cursos.model.CursoEvento;
import com.ecm.sigre.cursos.model.EstadoCurso;
import com.ecm.sigre.cursos.model.EstadoInscripcion;
import com.ecm.sigre.cursos.model.Inscripcion;
import com.ecm.sigre.cursos.repository.InscripcionRepository;
import com.ecm.sigre.ficha.service.FichaService;
import com.ecm.sigre.usuarios.model.Rol;
import com.ecm.sigre.usuarios.model.TipoDocumento;
import com.ecm.sigre.usuarios.model.Usuario;
import com.ecm.sigre.usuarios.repository.AfiliacionArlRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Pruebas de asistencia con QR, evaluacion y certificados (casos CP-06 a CP-08).
 * La fecha se fija con un reloj para que las pruebas no dependan del dia en que se ejecutan.
 */
@ExtendWith(MockitoExtension.class)
class CertificacionServiceTest {

    private static final ZoneId ZONA = ZoneId.of("America/Bogota");
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-16T15:00:00Z"), ZONA);

    @Mock
    private InscripcionRepository inscripcionRepositorio;

    @Mock
    private CertificadoRepository certificadoRepositorio;

    @Mock
    private AfiliacionArlRepository afiliacionRepositorio;

    @Mock
    private FichaService fichas;

    private CertificacionService servicio;
    private Inscripcion inscripcion;

    @BeforeEach
    void preparar() {
        servicio = new CertificacionService(inscripcionRepositorio, certificadoRepositorio, afiliacionRepositorio,
                fichas, RELOJ);
        CursoEvento curso = new CursoEvento();
        curso.setNombre("Trabajo Seguro en Alturas - Nivel Avanzado");
        curso.setDuracionHoras(40);
        curso.setFechaInicio(LocalDateTime.of(2026, 12, 14, 8, 0));
        curso.setFechaFin(LocalDateTime.of(2026, 12, 18, 17, 0));
        curso.setLugar("Pista 1");
        curso.setCupoMaximo(15);
        curso.setEstado(EstadoCurso.PROGRAMADO);
        ReflectionTestUtils.setField(curso, "id", 10L);
        Usuario usuario = new Usuario(TipoDocumento.CC, "1000000003", "Maria", "Perez",
                "maria.perez@correo.com", "hash", new Rol(Rol.ASISTENTE));
        ReflectionTestUtils.setField(usuario, "id", 3L);
        inscripcion = new Inscripcion();
        inscripcion.setUsuario(usuario);
        inscripcion.setCursoEvento(curso);
        inscripcion.setEstado(EstadoInscripcion.PAGADO);
        ReflectionTestUtils.setField(inscripcion, "id", 7L);
    }

    private void guardarDevuelveLoMismo() {
        when(inscripcionRepositorio.save(any(Inscripcion.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void registrarAsistenciaDebeAceptarElQrDeUnCursoQueYaInicio() {
        when(inscripcionRepositorio.buscarPorIdConBloqueo(7L)).thenReturn(Optional.of(inscripcion));
        guardarDevuelveLoMismo();

        InscripcionResponse r = servicio.registrarAsistencia("SIGRE-INS-7-3", false);

        assertEquals(LocalDateTime.now(RELOJ), r.asistencia());
    }

    @Test
    void registrarAsistenciaDebeRechazarUnaSegundaLectura() {
        inscripcion.registrarAsistencia(LocalDateTime.now(RELOJ));
        when(inscripcionRepositorio.buscarPorIdConBloqueo(7L)).thenReturn(Optional.of(inscripcion));

        ReglaNegocioException e = assertThrows(ReglaNegocioException.class,
                () -> servicio.registrarAsistencia("SIGRE-INS-7-3", false));

        assertEquals(HttpStatus.CONFLICT, e.getEstado());
    }

    @Test
    void registrarAsistenciaDebeRechazarTextoQueNoEsQrDeSigre() {
        ReglaNegocioException e = assertThrows(ReglaNegocioException.class,
                () -> servicio.registrarAsistencia("hola", false));

        assertEquals(HttpStatus.BAD_REQUEST, e.getEstado());
    }

    @Test
    void registrarAsistenciaDebeRechazarQrDeOtroUsuario() {
        when(inscripcionRepositorio.buscarPorIdConBloqueo(7L)).thenReturn(Optional.of(inscripcion));

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.registrarAsistencia("SIGRE-INS-7-99", false));
    }

    @Test
    void calificarDebeExigirAsistencia() {
        when(inscripcionRepositorio.buscarPorIdConBloqueo(7L)).thenReturn(Optional.of(inscripcion));

        ReglaNegocioException e = assertThrows(ReglaNegocioException.class,
                () -> servicio.calificar(7L, BigDecimal.valueOf(8), BigDecimal.valueOf(8)));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, e.getEstado());
    }

    @Test
    void calificarConNotaAprobatoriaDebeEmitirCertificadoFirmado() {
        inscripcion.registrarAsistencia(LocalDateTime.now(RELOJ));
        when(inscripcionRepositorio.buscarPorIdConBloqueo(7L)).thenReturn(Optional.of(inscripcion));
        when(certificadoRepositorio.count()).thenReturn(1L);
        when(certificadoRepositorio.save(any(Certificado.class))).thenAnswer(i -> i.getArgument(0));
        guardarDevuelveLoMismo();

        InscripcionResponse r = servicio.calificar(7L, new BigDecimal("7.5"), new BigDecimal("9"));

        assertEquals(new BigDecimal("8.25"), r.notaDefinitiva());
        assertEquals(EstadoInscripcion.APROBADO, r.estado());
        assertNotNull(r.certificado());
        assertEquals("CERT-TSA-2026-000894", r.certificado().numero());
        assertEquals(64, r.certificado().hash().length());
        assertEquals(LocalDate.of(2028, 6, 16), r.certificado().fechaVencimiento());
    }

    @Test
    void calificarConNotaMenorASieteNoDebeEmitirCertificado() {
        inscripcion.registrarAsistencia(LocalDateTime.now(RELOJ));
        when(inscripcionRepositorio.buscarPorIdConBloqueo(7L)).thenReturn(Optional.of(inscripcion));
        guardarDevuelveLoMismo();

        InscripcionResponse r = servicio.calificar(7L, BigDecimal.valueOf(6), BigDecimal.valueOf(7));

        assertEquals(EstadoInscripcion.NO_APROBADO, r.estado());
        assertNull(r.certificado());
    }

    @Test
    void verificarDebeConfirmarUnCertificadoIntegroYVigente() {
        inscripcion.registrarAsistencia(LocalDateTime.now(RELOJ));
        inscripcion.calificar(BigDecimal.valueOf(9), BigDecimal.valueOf(9));
        Certificado c = new Certificado(inscripcion, "CERT-TSA-2026-000900", LocalDate.now(RELOJ));
        when(certificadoRepositorio.findByNumero("CERT-TSA-2026-000900")).thenReturn(Optional.of(c));

        VerificacionResponse v = servicio.verificar(" cert-tsa-2026-000900 ");

        assertTrue(v.integro());
        assertTrue(v.vigente());
    }

    @Test
    void verificarDebeFallarSiNoExiste() {
        when(certificadoRepositorio.findByNumero("X")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.verificar("x"));
    }
}

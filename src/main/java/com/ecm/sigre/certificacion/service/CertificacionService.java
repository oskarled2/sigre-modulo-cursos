package com.ecm.sigre.certificacion.service;

import com.ecm.sigre.certificacion.dto.AfiliacionArlResponse;
import com.ecm.sigre.certificacion.dto.CertificadoEmitidoResponse;
import com.ecm.sigre.certificacion.dto.CertificadoResponse;
import com.ecm.sigre.certificacion.dto.VerificacionResponse;
import com.ecm.sigre.certificacion.model.Certificado;
import com.ecm.sigre.certificacion.repository.CertificadoRepository;
import com.ecm.sigre.common.exception.RecursoNoEncontradoException;
import com.ecm.sigre.common.exception.ReglaNegocioException;
import com.ecm.sigre.cursos.dto.InscripcionResponse;
import com.ecm.sigre.cursos.model.CursoEvento;
import com.ecm.sigre.cursos.model.EstadoCurso;
import com.ecm.sigre.cursos.model.Inscripcion;
import com.ecm.sigre.cursos.model.ReglasTsa;
import com.ecm.sigre.cursos.repository.InscripcionRepository;
import com.ecm.sigre.ficha.service.FichaService;
import com.ecm.sigre.registro.dto.PaginaResponse;
import com.ecm.sigre.usuarios.repository.AfiliacionArlRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Asistencia con codigo QR (RF-03), evaluacion y certificados de los cursos de alturas.
 */
@Service
public class CertificacionService {

    private static final int TAMANO_MAXIMO = 100;

    private final InscripcionRepository inscripcionRepositorio;
    private final CertificadoRepository certificadoRepositorio;
    private final AfiliacionArlRepository afiliacionRepositorio;
    private final FichaService fichas;
    private final Clock reloj;

    /**
     * Crea el servicio con sus repositorios y el reloj del sistema.
     *
     * @param inscripcionRepositorio repositorio de inscripciones
     * @param certificadoRepositorio repositorio de certificados
     * @param afiliacionRepositorio  repositorio de afiliaciones a ARL
     * @param fichas                 fichas de inscripcion, para saber si el participante puede ingresar
     * @param reloj                  reloj (se reemplaza en las pruebas)
     */
    public CertificacionService(InscripcionRepository inscripcionRepositorio,
                                CertificadoRepository certificadoRepositorio,
                                AfiliacionArlRepository afiliacionRepositorio,
                                FichaService fichas,
                                Clock reloj) {
        this.inscripcionRepositorio = inscripcionRepositorio;
        this.certificadoRepositorio = certificadoRepositorio;
        this.afiliacionRepositorio = afiliacionRepositorio;
        this.fichas = fichas;
        this.reloj = reloj;
    }

    /**
     * Devuelve la afiliacion a ARL vigente mas reciente del usuario.
     *
     * @param idUsuario identificador del usuario
     * @return afiliacion
     * @throws RecursoNoEncontradoException si no tiene ARL registrada
     */
    @Transactional(readOnly = true)
    public AfiliacionArlResponse afiliacion(Long idUsuario) {
        return afiliacionRepositorio.findFirstByUsuarioIdOrderByFechaFinCoberturaDesc(idUsuario)
                .map(AfiliacionArlResponse::desde)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El usuario " + idUsuario + " no tiene afiliacion a ARL registrada"));
    }

    /**
     * Certificados emitidos, del mas reciente al mas antiguo.
     *
     * @param texto        titular, curso, numero de certificado o documento
     * @param vigente      solo vigentes, solo vencidos o {@code null} para todos
     * @param idInstructor cuenta del instructor a cargo, o {@code null} para todos los cursos
     * @param pagina       pagina, desde 0
     * @param tamano       certificados por pagina
     * @return pagina de certificados
     */
    @Transactional(readOnly = true)
    public PaginaResponse<CertificadoEmitidoResponse> buscar(String texto, Boolean vigente, Long idInstructor,
                                                             int pagina, int tamano) {
        String buscado = texto.trim();
        String documento = buscado.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        LocalDate hoy = LocalDate.now(reloj);
        PageRequest orden = PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamano, 1), TAMANO_MAXIMO),
                Sort.by(Sort.Direction.DESC, "fechaExpedicion", "id"));
        return PaginaResponse.desde(certificadoRepositorio
                .buscar(buscado, documento.isEmpty() ? buscado : documento, vigente, hoy, idInstructor, orden)
                .map(c -> CertificadoEmitidoResponse.desde(c, hoy)));
    }

    /**
     * Registra la asistencia leyendo el codigo QR del participante (RF-03).
     *
     * @param codigoQr             texto del QR
     * @param loRegistraElPersonal si lo registra la administracion y no el instructor
     * @return la inscripcion con la asistencia registrada
     */
    @Transactional
    public InscripcionResponse registrarAsistencia(String codigoQr, boolean loRegistraElPersonal) {
        long[] leido = ReglasTsa.leerCodigoQr(codigoQr)
                .orElseThrow(() -> new ReglaNegocioException(HttpStatus.BAD_REQUEST, "El codigo no es un QR de SIGRE"));
        Inscripcion inscripcion = inscripcionRepositorio.buscarPorIdConBloqueo(leido[0])
                .filter(i -> i.getUsuario().getId() == leido[1])
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la inscripcion del codigo"));
        if (!inscripcion.estaActiva()) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT, "La inscripcion esta cancelada");
        }
        if (!estaEnCurso(inscripcion.getCursoEvento())) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "Solo se registra asistencia mientras el curso esta en curso");
        }
        if (inscripcion.getAsistencia() != null) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "La asistencia de " + inscripcion.getUsuario().nombreCompleto() + " ya estaba registrada");
        }
        fichas.exigirIngreso(inscripcion.getId(), loRegistraElPersonal);
        inscripcion.registrarAsistencia(LocalDateTime.now(reloj));
        return InscripcionResponse.desde(inscripcionRepositorio.save(inscripcion));
    }

    /**
     * Registra las notas. Si la definitiva es 7 o mas, emite el certificado firmado con SHA-256.
     *
     * @param idInscripcion identificador de la inscripcion
     * @param teorica       nota teorica
     * @param practica      nota practica
     * @return la inscripcion calificada
     */
    @Transactional
    public InscripcionResponse calificar(Long idInscripcion, BigDecimal teorica, BigDecimal practica) {
        Inscripcion inscripcion = inscripcionRepositorio.buscarPorIdConBloqueo(idInscripcion)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una inscripcion con id " + idInscripcion));
        if (inscripcion.getAsistencia() == null) {
            throw new ReglaNegocioException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "No se puede calificar a quien no tiene asistencia registrada");
        }
        if (inscripcion.getNotaDefinitiva() != null) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT, "Esta inscripcion ya fue calificada");
        }
        if (inscripcion.calificar(teorica, practica)) {
            LocalDate hoy = LocalDate.now(reloj);
            String numero = String.format("CERT-TSA-%d-%06d", hoy.getYear(), certificadoRepositorio.count() + 893);
            Certificado certificado = certificadoRepositorio.save(new Certificado(inscripcion, numero, hoy));
            inscripcion.setCertificado(certificado);
        }
        return InscripcionResponse.desde(inscripcionRepositorio.save(inscripcion));
    }

    /**
     * Verificacion publica: confirma si el certificado existe, si fue alterado y si esta vigente.
     *
     * @param numero numero del certificado
     * @return resultado de la verificacion
     */
    @Transactional(readOnly = true)
    public VerificacionResponse verificar(String numero) {
        Certificado certificado = certificadoRepositorio.findByNumero(numero.trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un certificado con ese numero"));
        return new VerificacionResponse(CertificadoResponse.desde(certificado), certificado.esIntegro(),
                certificado.estaVigente(LocalDate.now(reloj)));
    }

    /** El curso esta en curso si asi esta marcado, o si esta programado y hoy esta entre su inicio y su fin. */
    private boolean estaEnCurso(CursoEvento curso) {
        if (curso.getEstado() == EstadoCurso.EN_CURSO) {
            return true;
        }
        LocalDateTime ahora = LocalDateTime.now(reloj);
        return curso.getEstado() == EstadoCurso.PROGRAMADO
                && !curso.getFechaInicio().toLocalDate().isAfter(ahora.toLocalDate())
                && !curso.getFechaFin().isBefore(ahora);
    }
}

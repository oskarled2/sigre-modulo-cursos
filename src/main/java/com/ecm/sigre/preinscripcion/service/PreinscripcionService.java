package com.ecm.sigre.preinscripcion.service;

import com.ecm.sigre.common.exception.RecursoNoEncontradoException;
import com.ecm.sigre.common.exception.ReglaNegocioException;
import com.ecm.sigre.cursos.model.CursoEvento;
import com.ecm.sigre.cursos.model.EstadoCurso;
import com.ecm.sigre.cursos.model.EstadoInscripcion;
import com.ecm.sigre.cursos.repository.CursoEventoRepository;
import com.ecm.sigre.cursos.repository.InscripcionRepository;
import com.ecm.sigre.cursos.service.InscripcionService;
import com.ecm.sigre.ficha.dto.FichaRequest;
import com.ecm.sigre.ficha.service.FichaService;
import com.ecm.sigre.preinscripcion.dto.AprobacionResponse;
import com.ecm.sigre.preinscripcion.dto.CursoAbiertoResponse;
import com.ecm.sigre.preinscripcion.dto.PreinscripcionRequest;
import com.ecm.sigre.preinscripcion.dto.PreinscripcionResponse;
import com.ecm.sigre.preinscripcion.model.AutorizacionDatos;
import com.ecm.sigre.preinscripcion.model.EstadoPreinscripcion;
import com.ecm.sigre.preinscripcion.model.Preinscripcion;
import com.ecm.sigre.preinscripcion.repository.PreinscripcionRepository;
import com.ecm.sigre.registro.dto.PaginaResponse;
import com.ecm.sigre.usuarios.dto.ArlDatos;
import com.ecm.sigre.usuarios.dto.ClaveTemporalResponse;
import com.ecm.sigre.usuarios.dto.CuentaRequest;
import com.ecm.sigre.usuarios.dto.RolCuenta;
import com.ecm.sigre.usuarios.model.Rol;
import com.ecm.sigre.usuarios.model.Usuario;
import com.ecm.sigre.usuarios.repository.UsuarioRepository;
import com.ecm.sigre.usuarios.service.CuentaService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Preinscripcion publica y su revision por la administracion. */
@Service
@Transactional(readOnly = true)
public class PreinscripcionService {

    private static final int TAMANO_MAXIMO = 100;

    private final PreinscripcionRepository preinscripciones;
    private final CursoEventoRepository cursos;
    private final InscripcionRepository inscripciones;
    private final UsuarioRepository usuarios;
    private final CuentaService cuentas;
    private final InscripcionService inscripcionServicio;
    private final FichaService fichas;
    private final ObjectMapper json;
    private final Clock reloj;

    public PreinscripcionService(PreinscripcionRepository preinscripciones, CursoEventoRepository cursos,
                                 InscripcionRepository inscripciones, UsuarioRepository usuarios,
                                 CuentaService cuentas, InscripcionService inscripcionServicio, FichaService fichas,
                                 ObjectMapper json, Clock reloj) {
        this.preinscripciones = preinscripciones;
        this.cursos = cursos;
        this.inscripciones = inscripciones;
        this.usuarios = usuarios;
        this.cuentas = cuentas;
        this.inscripcionServicio = inscripcionServicio;
        this.fichas = fichas;
        this.json = json;
        this.reloj = reloj;
    }

    /** Cursos programados que no han iniciado, del mas proximo al mas lejano. */
    public List<CursoAbiertoResponse> cursosAbiertos() {
        return cursos.findByEstadoAndFechaInicioAfterOrderByFechaInicioAsc(EstadoCurso.PROGRAMADO,
                        LocalDateTime.now(reloj)).stream()
                .map(c -> CursoAbiertoResponse.desde(c, tieneCupo(c)))
                .toList();
    }

    /**
     * Guarda la solicitud. La respuesta es la misma si el documento ya tenia una cuenta o una solicitud pendiente,
     * para no revelar quien esta registrado; en el segundo caso se conserva la primera.
     */
    @Transactional
    public void solicitar(PreinscripcionRequest s) {
        CursoEvento curso = cursos.findById(s.idCurso())
                .filter(c -> c.getEstado() == EstadoCurso.PROGRAMADO && !c.haIniciado())
                .orElseThrow(() -> conflicto("El curso ya no recibe inscripciones. Elige otro"));
        if (!tieneCupo(curso)) {
            throw conflicto("El curso ya no tiene cupos. Elige otro");
        }
        if (!AutorizacionDatos.VIGENTE.version().equals(s.versionAutorizacion())) {
            throw conflicto("El texto de autorizacion cambio. Recarga la pagina y leelo de nuevo");
        }
        String documento = CuentaService.documentoValido(s.numeroDocumento());
        if (preinscripciones.existsByCursoIdAndNumeroDocumentoAndEstado(curso.getId(), documento,
                EstadoPreinscripcion.PENDIENTE)) {
            return;
        }
        preinscripciones.save(new Preinscripcion(curso, s.tipoDocumento(), documento, s.nombre().trim(),
                s.apellido().trim(), s.correo().trim().toLowerCase(Locale.ROOT), s.datos().telefono(),
                escribir(s.datos()), s.versionAutorizacion(), LocalDateTime.now(reloj)));
    }

    /** Las pendientes salen por orden de llegada; las revisadas, de la mas reciente a la mas antigua. */
    public PaginaResponse<PreinscripcionResponse> buscar(EstadoPreinscripcion estado, String texto, int pagina,
                                                         int tamano) {
        String buscado = texto.trim();
        String documento = CuentaService.normalizarDocumento(buscado);
        Sort orden = estado == EstadoPreinscripcion.PENDIENTE ? Sort.by("id")
                : Sort.by(Sort.Direction.DESC, "fechaRevision", "id");
        Page<Preinscripcion> encontradas = preinscripciones.buscar(estado, buscado,
                documento.isEmpty() ? buscado : documento,
                PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamano, 1), TAMANO_MAXIMO), orden));
        Map<String, Usuario> existentes = estado != EstadoPreinscripcion.PENDIENTE ? Map.of()
                : usuarios.findByNumeroDocumentoIn(encontradas.map(Preinscripcion::getNumeroDocumento).toList())
                        .stream().collect(Collectors.toMap(Usuario::getNumeroDocumento, Function.identity()));
        return PaginaResponse.desde(encontradas.map(p -> PreinscripcionResponse.desde(p, leer(p.getDatosFicha()),
                existentes.get(p.getNumeroDocumento()))));
    }

    /**
     * Crea la cuenta si hace falta, inscribe a la persona y llena su ficha. Si algo no cumple, no se guarda nada.
     * A una cuenta existente no se le cambian los datos: el formulario es publico y cualquiera pudo escribirlo.
     */
    @Transactional
    public AprobacionResponse aprobar(Long id, ArlDatos arl, Long idUsuario) {
        Preinscripcion p = pendiente(id);
        Usuario existente = usuarios.findByNumeroDocumento(p.getNumeroDocumento()).orElse(null);
        ClaveTemporalResponse nueva = null;
        Long idParticipante;
        if (existente == null) {
            nueva = cuentas.crear(new CuentaRequest(RolCuenta.ASISTENTE, p.getTipoDocumento(),
                    p.getNumeroDocumento(), p.getNombre(), p.getApellido(), p.getCorreo(), null, arl));
            idParticipante = nueva.cuenta().id();
        } else {
            if (!Rol.ASISTENTE.equals(existente.getRol().getNombre())) {
                throw conflicto("Ese documento es de una cuenta del personal, no de un participante");
            }
            idParticipante = existente.getId();
            if (arl != null) {
                cuentas.registrarArl(idParticipante, arl);
            }
        }
        Long idInscripcion = inscripcionServicio.inscribir(p.getCurso().getId(), idParticipante).id();
        fichas.guardar(idInscripcion, leer(p.getDatosFicha()));
        p.aprobar(idUsuario, LocalDateTime.now(reloj));
        return new AprobacionResponse(idInscripcion, nueva);
    }

    @Transactional
    public void rechazar(Long id, String motivo, Long idUsuario) {
        pendiente(id).rechazar(motivo.trim(), idUsuario, LocalDateTime.now(reloj));
    }

    private Preinscripcion pendiente(Long id) {
        Preinscripcion p = preinscripciones.buscarParaRevisar(id).orElseThrow(() ->
                new RecursoNoEncontradoException("No existe una preinscripcion con id " + id));
        if (p.getEstado() != EstadoPreinscripcion.PENDIENTE) {
            throw conflicto("Esta preinscripcion ya fue revisada");
        }
        return p;
    }

    private boolean tieneCupo(CursoEvento curso) {
        return inscripciones.countByCursoEventoIdAndEstadoNot(curso.getId(), EstadoInscripcion.CANCELADO)
                < curso.getCupoMaximo();
    }

    private static ReglaNegocioException conflicto(String mensaje) {
        return new ReglaNegocioException(HttpStatus.CONFLICT, mensaje);
    }

    private String escribir(FichaRequest datos) {
        try {
            return json.writeValueAsString(datos);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudieron guardar los datos de la preinscripcion", e);
        }
    }

    private FichaRequest leer(String datos) {
        try {
            return datos == null ? null : json.readValue(datos, FichaRequest.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudieron leer los datos de la preinscripcion", e);
        }
    }
}

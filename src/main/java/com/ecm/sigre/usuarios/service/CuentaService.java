package com.ecm.sigre.usuarios.service;

import com.ecm.sigre.common.exception.RecursoNoEncontradoException;
import com.ecm.sigre.common.exception.ReglaNegocioException;
import com.ecm.sigre.cursos.repository.CursoEventoRepository;
import com.ecm.sigre.cursos.repository.CursoEventoRepository.CursosPorInstructor;
import com.ecm.sigre.registro.dto.PaginaResponse;
import com.ecm.sigre.seguridad.ControlIntentos;
import com.ecm.sigre.usuarios.dto.ArlDatos;
import com.ecm.sigre.usuarios.dto.ClaveTemporalResponse;
import com.ecm.sigre.usuarios.dto.CuentaRequest;
import com.ecm.sigre.usuarios.dto.CuentaResponse;
import com.ecm.sigre.usuarios.dto.LicenciaDatos;
import com.ecm.sigre.usuarios.dto.RolCuenta;
import com.ecm.sigre.usuarios.model.AfiliacionArl;
import com.ecm.sigre.usuarios.model.Instructor;
import com.ecm.sigre.usuarios.model.Usuario;
import com.ecm.sigre.usuarios.repository.AfiliacionArlRepository;
import com.ecm.sigre.usuarios.repository.InstructorRepository;
import com.ecm.sigre.usuarios.repository.RolRepository;
import com.ecm.sigre.usuarios.repository.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Cuentas de participantes e instructores. Las administrativas no se pueden ver ni cambiar desde aqui. */
@Service
public class CuentaService {

    private static final int TAMANO_MAXIMO = 100;
    private static final int LARGO_DOCUMENTO = 20;

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final InstructorRepository instructores;
    private final AfiliacionArlRepository afiliaciones;
    private final CursoEventoRepository cursos;
    private final PasswordEncoder claves;
    private final ControlIntentos intentos;
    private final Clock reloj;

    public CuentaService(UsuarioRepository usuarios, RolRepository roles, InstructorRepository instructores,
                         AfiliacionArlRepository afiliaciones, CursoEventoRepository cursos, PasswordEncoder claves,
                         ControlIntentos intentos, Clock reloj) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.instructores = instructores;
        this.afiliaciones = afiliaciones;
        this.cursos = cursos;
        this.claves = claves;
        this.intentos = intentos;
        this.reloj = reloj;
    }

    /** Busca por nombre, correo o comienzo del documento. {@code activo} null incluye todas. */
    @Transactional(readOnly = true)
    public PaginaResponse<CuentaResponse> buscar(RolCuenta rol, String texto, Boolean activo, int pagina,
                                                 int tamano) {
        String buscado = texto.trim();
        String documento = normalizarDocumento(buscado);
        Page<Usuario> encontrados = usuarios.buscarCuentas(rol.name(), buscado,
                documento.isEmpty() ? buscado : documento, activo,
                PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamano, 1), TAMANO_MAXIMO),
                        Sort.by("apellido", "nombre", "id")));
        Map<Long, CuentaResponse> respuestas = responder(encontrados.getContent()).stream()
                .collect(Collectors.toMap(CuentaResponse::id, Function.identity()));
        return PaginaResponse.desde(encontrados.map(u -> respuestas.get(u.getId())));
    }

    /** Crea la cuenta con una clave temporal que la persona debe cambiar al entrar. */
    @Transactional
    public ClaveTemporalResponse crear(CuentaRequest solicitud) {
        validar(solicitud);
        String documento = documentoValido(solicitud.numeroDocumento());
        String correo = correo(solicitud);
        exigirSinRepetir(null, documento, correo, solicitud.licencia());
        String clave = GeneradorClave.nueva();
        Usuario usuario = new Usuario(solicitud.tipoDocumento(), documento, solicitud.nombre().trim(),
                solicitud.apellido().trim(), correo, claves.encode(clave),
                roles.findByNombre(solicitud.rol().name()).orElseThrow());
        usuario.exigirCambioDeClave();
        return guardar(() -> {
            usuarios.saveAndFlush(usuario);
            guardarDetalle(usuario, solicitud);
            return new ClaveTemporalResponse(responder(usuario), clave);
        });
    }

    @Transactional
    public CuentaResponse actualizar(Long id, CuentaRequest solicitud) {
        Usuario usuario = buscarCuenta(id);
        if (!usuario.getRol().getNombre().equals(solicitud.rol().name())) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT, "El rol de una cuenta no se puede cambiar");
        }
        validar(solicitud);
        String documento = documentoValido(solicitud.numeroDocumento());
        String correo = correo(solicitud);
        exigirSinRepetir(id, documento, correo, solicitud.licencia());
        usuario.actualizarDatos(solicitud.tipoDocumento(), documento, solicitud.nombre().trim(),
                solicitud.apellido().trim(), correo);
        return guardar(() -> {
            usuarios.flush();
            guardarDetalle(usuario, solicitud);
            return responder(usuario);
        });
    }

    /** Registra o renueva la ARL sin cambiar los demas datos de la cuenta. */
    @Transactional
    public void registrarArl(Long id, ArlDatos arl) {
        validar(arl);
        guardarArl(buscarCuenta(id), arl);
    }

    /** Desactivar cierra las sesiones abiertas de la cuenta, tambien si despues se vuelve a activar. */
    @Transactional
    public CuentaResponse cambiarEstado(Long id, boolean activo) {
        Usuario usuario = buscarCuenta(id);
        if (usuario.isActivo() && !activo) {
            usuario.cerrarSesiones();
        }
        usuario.setActivo(activo);
        return responder(usuario);
    }

    /** Reemplaza la clave cuando la persona la olvido. Cierra sus sesiones y levanta los bloqueos por intentos. */
    @Transactional
    public ClaveTemporalResponse asignarClaveTemporal(Long id) {
        Usuario usuario = buscarCuenta(id);
        String clave = GeneradorClave.nueva();
        usuario.cambiarClave(claves.encode(clave));
        usuario.exigirCambioDeClave();
        // Los bloqueos se levantan solo si la clave quedo guardada
        usuarios.flush();
        intentos.limpiar(usuario.getCorreo().toLowerCase(Locale.ROOT));
        intentos.limpiar(ControlIntentos.cambioDeClave(id));
        return new ClaveTemporalResponse(responder(usuario), clave);
    }

    private Usuario buscarCuenta(Long id) {
        return usuarios.buscarParaCambiar(id).filter(u -> esAdministrable(u.getRol().getNombre()))
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un participante o instructor con id " + id));
    }

    private static boolean esAdministrable(String rol) {
        return List.of(RolCuenta.values()).stream().anyMatch(r -> r.name().equals(rol));
    }

    private void validar(CuentaRequest s) {
        boolean esInstructor = s.rol() == RolCuenta.INSTRUCTOR;
        if (esInstructor && s.licencia() == null) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST, "Completa los datos de la licencia SST");
        }
        if (!esInstructor && s.licencia() != null || esInstructor && s.arl() != null) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "La licencia es solo para instructores y la ARL solo para participantes");
        }
        validar(s.arl());
    }

    private static void validar(ArlDatos arl) {
        if (arl != null && arl.fin().isBefore(arl.inicio())) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "La cobertura de la ARL no puede terminar antes de empezar");
        }
    }

    /** Sin puntos ni espacios, igual que en el registro historico, para que las certificaciones coincidan. */
    public static String normalizarDocumento(String documento) {
        return documento.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }

    public static String documentoValido(String numero) {
        String documento = normalizarDocumento(numero);
        if (documento.isEmpty() || documento.length() > LARGO_DOCUMENTO) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST, "El numero de documento no es valido");
        }
        return documento;
    }

    private static String correo(CuentaRequest solicitud) {
        return solicitud.correo().trim().toLowerCase(Locale.ROOT);
    }

    private void exigirSinRepetir(Long id, String documento, String correo, LicenciaDatos licencia) {
        if (usuarios.findByNumeroDocumento(documento).filter(u -> !u.getId().equals(id)).isPresent()) {
            throw repetido("Ya existe una cuenta con ese documento");
        }
        if (usuarios.findByCorreoIgnoreCase(correo).filter(u -> !u.getId().equals(id)).isPresent()) {
            throw repetido("Ya existe una cuenta con ese correo");
        }
        if (licencia != null && instructores.findByNumeroLicenciaIgnoreCase(licencia.numero().trim())
                .filter(i -> !i.getUsuario().getId().equals(id)).isPresent()) {
            throw repetido("Otro instructor ya tiene ese numero de licencia");
        }
    }

    private static ReglaNegocioException repetido(String mensaje) {
        return new ReglaNegocioException(HttpStatus.CONFLICT, mensaje);
    }

    /** Si dos personas guardan el mismo dato a la vez, lo impide la base de datos y aqui se explica. */
    private <T> T guardar(Supplier<T> accion) {
        try {
            return accion.get();
        } catch (DataIntegrityViolationException e) {
            throw repetido("Ya existe una cuenta con ese documento, correo o licencia");
        }
    }

    private void guardarDetalle(Usuario usuario, CuentaRequest solicitud) {
        if (solicitud.licencia() != null) {
            guardarLicencia(usuario, solicitud.licencia());
        }
        if (solicitud.arl() != null) {
            guardarArl(usuario, solicitud.arl());
        }
    }

    private void guardarLicencia(Usuario usuario, LicenciaDatos l) {
        Instructor instructor = instructores.findByUsuarioId(usuario.getId())
                .orElseGet(() -> new Instructor(usuario, "", "", l.vencimiento()));
        instructor.actualizarLicencia(l.especialidad().trim(), l.numero().trim(), l.vencimiento());
        instructores.saveAndFlush(instructor);
    }

    /** Una cobertura que empieza despues de la guardada es una renovacion; si no, es una correccion. */
    private void guardarArl(Usuario usuario, ArlDatos a) {
        AfiliacionArl actual = afiliaciones.findFirstByUsuarioIdOrderByFechaFinCoberturaDesc(usuario.getId())
                .filter(anterior -> !a.inicio().isAfter(anterior.getFechaFinCobertura()))
                .orElse(null);
        if (actual == null) {
            afiliaciones.save(new AfiliacionArl(usuario, a.nombre().trim(), a.nivelRiesgo(), a.inicio(), a.fin()));
        } else {
            actual.actualizar(a.nombre().trim(), a.nivelRiesgo(), a.inicio(), a.fin());
        }
    }

    private CuentaResponse responder(Usuario usuario) {
        return responder(List.of(usuario)).get(0);
    }

    private List<CuentaResponse> responder(List<Usuario> cuentas) {
        List<Long> ids = cuentas.stream().map(Usuario::getId).toList();
        Map<Long, Instructor> porCuenta = instructores.findByUsuarioIdIn(ids).stream()
                .collect(Collectors.toMap(i -> i.getUsuario().getId(), Function.identity()));
        Map<Long, AfiliacionArl> arl = afiliaciones.findByUsuarioIdInOrderByFechaFinCoberturaDesc(ids).stream()
                .collect(Collectors.toMap(a -> a.getUsuario().getId(), Function.identity(), (ultima, otra) -> ultima));
        Map<Long, Long> pendientesPorInstructor = porCuenta.isEmpty() ? Map.of()
                : cursos.contarSinTerminar(porCuenta.values().stream().map(Instructor::getId).toList(),
                        LocalDateTime.now(reloj)).stream()
                        .collect(Collectors.toMap(CursosPorInstructor::idInstructor, CursosPorInstructor::cantidad));
        return cuentas.stream().map(u -> {
            Instructor i = porCuenta.get(u.getId());
            long pendientes = i == null ? 0 : pendientesPorInstructor.getOrDefault(i.getId(), 0L);
            return CuentaResponse.desde(u, i, arl.get(u.getId()), pendientes);
        }).toList();
    }
}

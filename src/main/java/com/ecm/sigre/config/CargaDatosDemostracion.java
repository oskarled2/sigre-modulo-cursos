package com.ecm.sigre.config;

import com.ecm.sigre.certificacion.model.Certificado;
import com.ecm.sigre.certificacion.repository.CertificadoRepository;
import com.ecm.sigre.cursos.model.CursoEvento;
import com.ecm.sigre.cursos.model.EstadoCurso;
import com.ecm.sigre.cursos.model.EstadoInscripcion;
import com.ecm.sigre.cursos.model.Inscripcion;
import com.ecm.sigre.cursos.repository.CursoEventoRepository;
import com.ecm.sigre.cursos.repository.InscripcionRepository;
import com.ecm.sigre.registro.model.ProgramaFormacion;
import com.ecm.sigre.usuarios.model.AfiliacionArl;
import com.ecm.sigre.usuarios.model.Instructor;
import com.ecm.sigre.usuarios.model.Rol;
import com.ecm.sigre.usuarios.model.TipoDocumento;
import com.ecm.sigre.usuarios.model.Usuario;
import com.ecm.sigre.usuarios.repository.AfiliacionArlRepository;
import com.ecm.sigre.usuarios.repository.InstructorRepository;
import com.ecm.sigre.usuarios.repository.RolRepository;
import com.ecm.sigre.usuarios.repository.UsuarioRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Carga datos de demostracion (un administrador, un instructor y dos asistentes) para
 * poder probar el modulo sin tener aun el modulo de registro de usuarios.
 *
 * <p>Solo se ejecuta cuando la propiedad {@code sigre.datos-demo} es {@code true}
 * (el perfil {@code dev} la activa) y la tabla de usuarios esta vacia. Las contrasenas
 * se guardan cifradas con BCrypt.</p>
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "sigre.datos-demo", havingValue = "true")
public class CargaDatosDemostracion implements ApplicationRunner {

    private static final String CLAVE_DEMO = "Sigre2026*";

    private final RolRepository rolRepositorio;
    private final UsuarioRepository usuarioRepositorio;
    private final InstructorRepository instructorRepositorio;
    private final AfiliacionArlRepository afiliacionRepositorio;
    private final CursoEventoRepository cursoRepositorio;
    private final InscripcionRepository inscripcionRepositorio;
    private final CertificadoRepository certificadoRepositorio;

    /**
     * Crea el cargador con los repositorios necesarios.
     *
     * @param rolRepositorio        repositorio de roles
     * @param usuarioRepositorio    repositorio de usuarios
     * @param instructorRepositorio repositorio de instructores
     */
    public CargaDatosDemostracion(RolRepository rolRepositorio, UsuarioRepository usuarioRepositorio,
                                  InstructorRepository instructorRepositorio,
                                  AfiliacionArlRepository afiliacionRepositorio,
                                  CursoEventoRepository cursoRepositorio,
                                  InscripcionRepository inscripcionRepositorio,
                                  CertificadoRepository certificadoRepositorio) {
        this.rolRepositorio = rolRepositorio;
        this.usuarioRepositorio = usuarioRepositorio;
        this.instructorRepositorio = instructorRepositorio;
        this.afiliacionRepositorio = afiliacionRepositorio;
        this.cursoRepositorio = cursoRepositorio;
        this.inscripcionRepositorio = inscripcionRepositorio;
        this.certificadoRepositorio = certificadoRepositorio;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (usuarioRepositorio.count() > 0) {
            return;
        }
        String hash = new BCryptPasswordEncoder().encode(CLAVE_DEMO);

        usuarioRepositorio.save(new Usuario(TipoDocumento.CC, "1000000001", "Elkin", "Caicedo Martelo",
                "admin@ecm.com", hash, buscarRol("ADMIN")));

        Usuario usuarioInstructor = usuarioRepositorio.save(new Usuario(TipoDocumento.CC, "1000000002",
                "Carlos", "Ortega", "instructor@ecm.com", hash, buscarRol("INSTRUCTOR")));
        Instructor instructor = instructorRepositorio.save(new Instructor(usuarioInstructor, "ALTURAS", "SST-ALT-0001",
                LocalDate.now().plusYears(1)));

        Usuario maria = usuarioRepositorio.save(new Usuario(TipoDocumento.CC, "1000000003", "Maria", "Perez",
                "maria.perez@correo.com", hash, buscarRol(Rol.ASISTENTE)));
        Usuario juan = usuarioRepositorio.save(new Usuario(TipoDocumento.CC, "1000000004", "Juan", "Gomez",
                "juan.gomez@correo.com", hash, buscarRol(Rol.ASISTENTE)));
        Usuario luis = usuarioRepositorio.save(new Usuario(TipoDocumento.CC, "1000000005", "Luis Fernando", "Torres",
                "luis.torres@correo.com", hash, buscarRol(Rol.ASISTENTE)));
        usuarioRepositorio.save(new Usuario(TipoDocumento.CC, "1000000006", "Diana Patricia", "Mora",
                "diana.mora@correo.com", hash, buscarRol(Rol.ASISTENTE)));

        // ARL (RF-01): Maria nivel V vigente, Juan nivel V que vence en 10 dias, Luis nivel IV, Diana sin ARL
        LocalDate hoy = LocalDate.now();
        afiliacionRepositorio.save(new AfiliacionArl(maria, "ARL SURA", "V", hoy.minusDays(200), hoy.plusDays(200)));
        afiliacionRepositorio.save(new AfiliacionArl(juan, "Positiva", "V", hoy.minusDays(300), hoy.plusDays(10)));
        afiliacionRepositorio.save(new AfiliacionArl(luis, "Colmena", "IV", hoy.minusDays(100), hoy.plusDays(300)));

        cargarCursos(instructor, maria, juan);
    }

    /** Cursos con fechas relativas a hoy: uno en curso, dos por iniciar y uno finalizado con certificado. */
    private void cargarCursos(Instructor instructor, Usuario maria, Usuario juan) {
        LocalDateTime hoy = LocalDate.now().atTime(8, 0);
        CursoEvento enCurso = cursoRepositorio.save(curso("Trabajo Seguro en Alturas - Nivel Avanzado", 40,
                hoy.minusDays(2), hoy.plusDays(2).withHour(17), EstadoCurso.EN_CURSO, instructor));
        cursoRepositorio.save(curso("Reentrenamiento en Trabajo Seguro en Alturas", 16,
                hoy.plusDays(21), hoy.plusDays(22).withHour(17), EstadoCurso.PROGRAMADO, instructor));
        cursoRepositorio.save(curso("Seguridad Industrial Basica", 32,
                hoy.plusDays(14).withHour(18), hoy.plusDays(18).withHour(21), EstadoCurso.PROGRAMADO, instructor));
        CursoEvento finalizado = cursoRepositorio.save(curso("Coordinador de Trabajo en Alturas", 80,
                hoy.minusDays(130), hoy.minusDays(126).withHour(17), EstadoCurso.FINALIZADO, instructor));

        inscripcionRepositorio.save(inscripcion(maria, enCurso, hoy.minusDays(20)));
        inscripcionRepositorio.save(inscripcion(juan, enCurso, hoy.minusDays(15)));

        Inscripcion aprobada = inscripcion(maria, finalizado, hoy.minusDays(140));
        aprobada.registrarAsistencia(finalizado.getFechaInicio().minusMinutes(15));
        aprobada.calificar(new BigDecimal("9.2"), new BigDecimal("9.6"));
        aprobada = inscripcionRepositorio.save(aprobada);
        LocalDate expedicion = finalizado.getFechaFin().toLocalDate();
        certificadoRepositorio.save(new Certificado(aprobada,
                String.format("CERT-TSA-%d-000892", expedicion.getYear()), expedicion));
    }

    private CursoEvento curso(String nombre, int horas, LocalDateTime inicio, LocalDateTime fin,
                              EstadoCurso estado, Instructor instructor) {
        CursoEvento curso = new CursoEvento();
        curso.setNombre(nombre);
        curso.setPrograma(ProgramaFormacion.deducir(nombre));
        curso.setDuracionHoras(horas);
        curso.setFechaInicio(inicio);
        curso.setFechaFin(fin);
        curso.setLugar("Pista de entrenamiento - Sede Mamonal");
        curso.setCupoMaximo(15);
        curso.setEstado(estado);
        curso.setInstructor(instructor);
        return curso;
    }

    private Inscripcion inscripcion(Usuario usuario, CursoEvento curso, LocalDateTime fecha) {
        Inscripcion inscripcion = new Inscripcion();
        inscripcion.setUsuario(usuario);
        inscripcion.setCursoEvento(curso);
        inscripcion.setEstado(EstadoInscripcion.PAGADO);
        inscripcion.setFechaInscripcion(fecha);
        return inscripcion;
    }

    /** Busca un rol ya cargado por {@link CargaRolesIniciales}. */
    private Rol buscarRol(String nombre) {
        return rolRepositorio.findByNombre(nombre).orElseThrow();
    }
}

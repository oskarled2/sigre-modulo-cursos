package com.ecm.sigre.usuarios;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

/** Pruebas de las cuentas y del cambio de clave, con sesiones reales y personas ficticias. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class CuentaApiTest {

    private static final AtomicInteger SERIE = new AtomicInteger(100);
    private static final String CLAVE_DEMO = "Sigre2026*";
    private static final String CLAVE_NUEVA = "caballo-lento-22";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    private String admin;
    private int n;

    @BeforeEach
    void entrarComoAdministrador() throws Exception {
        admin = token("admin@ecm.com", CLAVE_DEMO);
        n = SERIE.incrementAndGet();
    }

    @Test
    void unaCuentaNuevaSoloDebePoderCambiarSuClave() throws Exception {
        String creada = crear(participante(n, null)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.cuenta.debeCambiarClave").value(true))
                .andExpect(jsonPath("$.cuenta.rol").value("ASISTENTE"))
                .andReturn().getResponse().getContentAsString();
        String temporal = JsonPath.read(creada, "$.claveTemporal");
        int id = JsonPath.read(creada, "$.cuenta.id");
        assertFalse(jdbc.queryForObject("select password_hash from usuario where id_usuario = ?", String.class, id)
                .contains(temporal));

        entrar(correo(n), temporal).andExpect(jsonPath("$.debeCambiarClave").value(true));
        String limitada = token(correo(n), temporal);
        for (String ruta : new String[]{"/api/cursos", "/api/autorizacion-salud",
                "/api/usuarios/" + id + "/inscripciones"}) {
            con(limitada, get(ruta)).andExpect(status().isForbidden());
        }

        String cuerpo = cambiar(limitada, temporal, CLAVE_NUEVA).andExpect(status().isOk())
                .andExpect(jsonPath("$.debeCambiarClave").value(false))
                .andReturn().getResponse().getContentAsString();
        con("Bearer " + JsonPath.read(cuerpo, "$.token"), get("/api/cursos")).andExpect(status().isOk());
        con(limitada, get("/api/cursos")).andExpect(status().isUnauthorized());
        entrar(correo(n), temporal).andExpect(status().isUnauthorized());
        entrar(correo(n), CLAVE_NUEVA).andExpect(status().isOk());
    }

    @ParameterizedTest
    @CsvSource({"otra-cosa-99,clave-larga-77,La clave actual", "ACTUAL,corta,Los datos enviados",
            "ACTUAL,ACTUAL,distinta", "ACTUAL,mi-DOCUMENTO-x,documento", "ACTUAL,TILDES,larga"})
    void unCambioDeClaveInvalidoDebeRechazarse(String actual, String nueva, String motivo) throws Exception {
        String temporal = JsonPath.read(crear(participante(n, null)).andReturn().getResponse().getContentAsString(),
                "$.claveTemporal");
        String clave = nueva.replace("ACTUAL", temporal).replace("DOCUMENTO", documento(n))
                .replace("TILDES", "á".repeat(40));
        cambiar(token(correo(n), temporal), actual.replace("ACTUAL", temporal), clave)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString(motivo)));
        entrar(correo(n), temporal).andExpect(status().isOk());
    }

    @Test
    void adivinarLaClaveActualDebeTenerLimite() throws Exception {
        String temporal = JsonPath.read(crear(participante(n, null)).andReturn().getResponse().getContentAsString(),
                "$.claveTemporal");
        String sesion = token(correo(n), temporal);
        for (int i = 0; i < 5; i++) {
            cambiar(sesion, "no-es-esta-" + i, CLAVE_NUEVA).andExpect(status().isBadRequest());
        }
        cambiar(sesion, temporal, CLAVE_NUEVA).andExpect(status().isTooManyRequests());

        // Una clave temporal nueva tambien levanta este bloqueo
        String otra = JsonPath.read(con(admin, post("/api/usuarios/" + idDe(n) + "/clave-temporal"))
                .andReturn().getResponse().getContentAsString(), "$.claveTemporal");
        cambiar(token(correo(n), otra), otra, CLAVE_NUEVA).andExpect(status().isOk());
    }

    @Test
    void losCambiosSimultaneosDebenHacerseUnoAUno() throws Exception {
        String temporal = JsonPath.read(crear(participante(n, null)).andReturn().getResponse().getContentAsString(),
                "$.claveTemporal");
        String sesion = token(correo(n), temporal);
        List<Integer> cambios = aLaVez(i -> cambiar(sesion, temporal, "caballo-lento-" + i));
        assertEquals(1, cambios.stream().filter(e -> e == 200).count(), cambios.toString());

        int id = idDe(n);
        LocalDate hoy = LocalDate.now();
        List<Integer> ediciones = aLaVez(i -> con(admin, json(put("/api/usuarios/" + id),
                participante(n, arl("V", hoy, hoy.plusDays(100 + i))))));
        assertEquals(List.of(200, 200, 200, 200), ediciones);
        assertEquals(1, afiliaciones(id));
    }

    @ParameterizedTest
    @ValueSource(strings = {"maria.perez@correo.com", "instructor@ecm.com"})
    void soloElPersonalAdministrativoDebeGestionarCuentas(String correo) throws Exception {
        String sesion = token(correo, CLAVE_DEMO);
        con(sesion, get("/api/usuarios?rol=ASISTENTE")).andExpect(status().isForbidden());
        con(sesion, json(post("/api/usuarios"), participante(n, null))).andExpect(status().isForbidden());
        con(sesion, json(put("/api/usuarios/4"), participante(n, null))).andExpect(status().isForbidden());
        con(sesion, json(patch("/api/usuarios/4/estado"), "{\"activo\":false}")).andExpect(status().isForbidden());
        con(sesion, post("/api/usuarios/4/clave-temporal")).andExpect(status().isForbidden());
    }

    @Test
    void lasCuentasAdministrativasNoDebenTocarseDesdeAqui() throws Exception {
        con(admin, post("/api/usuarios/1/clave-temporal")).andExpect(status().isNotFound());
        con(admin, json(patch("/api/usuarios/1/estado"), "{\"activo\":false}")).andExpect(status().isNotFound());
        con(admin, json(put("/api/usuarios/1"), participante(n, null))).andExpect(status().isNotFound());
        crear(participante(n, null).replace("ASISTENTE", "ADMIN")).andExpect(status().isBadRequest());
        con(admin, get("/api/usuarios?rol=ADMIN")).andExpect(status().isBadRequest());
    }

    @Test
    void noDebenRepetirseDocumentoCorreoNiLicencia() throws Exception {
        crear(participante(n, null)).andExpect(status().isCreated());
        int otra = SERIE.incrementAndGet();
        // El documento con puntos y el correo en mayusculas son los mismos
        crear(participante(otra, null).replace(documento(otra), "9.000.000." + n)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("documento")));
        crear(participante(otra, null).replace(correo(otra), correo(n).toUpperCase()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value(containsString("correo")));
        crear(instructor(otra, "sst-alt-0001", LocalDate.now().plusYears(1))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("licencia")));
        assertEquals(0, jdbc.queryForObject("select count(*) from usuario where numero_documento = ?",
                Integer.class, documento(otra)));
    }

    @Test
    void desactivarDebeCerrarLasSesionesYReactivarNoDebeRevivirlas() throws Exception {
        String luis = token("luis.torres@correo.com", CLAVE_DEMO);
        con(admin, json(patch("/api/usuarios/5/estado"), "{\"activo\":false}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
        con(luis, get("/api/cursos")).andExpect(status().isUnauthorized());
        entrar("luis.torres@correo.com", CLAVE_DEMO).andExpect(status().isUnauthorized());
        con(admin, json(patch("/api/usuarios/5/estado"), "{\"activo\":true}")).andExpect(status().isOk());
        con(luis, get("/api/cursos")).andExpect(status().isUnauthorized());
        entrar("luis.torres@correo.com", CLAVE_DEMO).andExpect(status().isOk());
    }

    @Test
    void laClaveTemporalDebeReemplazarLaOlvidadaYLevantarElBloqueo() throws Exception {
        String creada = crear(participante(n, null)).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(creada, "$.cuenta.id");
        for (int i = 0; i < 5; i++) {
            entrar(correo(n), "olvidada-" + i).andExpect(status().isUnauthorized());
        }
        entrar(correo(n), JsonPath.read(creada, "$.claveTemporal")).andExpect(status().isTooManyRequests());
        String nueva = JsonPath.read(con(admin, post("/api/usuarios/" + id + "/clave-temporal"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.claveTemporal");
        assertNotEquals(JsonPath.read(creada, "$.claveTemporal"), nueva);
        assertTrue(nueva.matches("(\\w{4}-){2}\\w{4}"));
        entrar(correo(n), nueva).andExpect(status().isOk())
                .andExpect(jsonPath("$.debeCambiarClave").value(true));
    }

    @Test
    void laArlRegistradaDebePermitirInscribirseEnAlturas() throws Exception {
        String creada = crear(participante(n, null)).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(creada, "$.cuenta.id");
        String inscripcion = "{\"idUsuario\":" + id + "}";
        con(admin, json(post("/api/cursos/2/inscripciones"), inscripcion)).andExpect(status().is(422));

        LocalDate hoy = LocalDate.now();
        String arl = arl("V", hoy.minusDays(5), hoy.plusDays(300));
        con(admin, json(put("/api/usuarios/" + id), participante(n, arl))).andExpect(status().isOk())
                .andExpect(jsonPath("$.arl.nivelRiesgo").value("V"));
        con(admin, json(post("/api/cursos/2/inscripciones"), inscripcion)).andExpect(status().isCreated());

        // Sin arl la afiliacion no cambia; corregirla no crea otra y renovarla si
        con(admin, json(put("/api/usuarios/" + id), participante(n, null)))
                .andExpect(jsonPath("$.arl.nombre").value("ARL Prueba"));
        con(admin, json(put("/api/usuarios/" + id), participante(n, arl("IV", hoy.minusDays(5), hoy.plusDays(200)))))
                .andExpect(jsonPath("$.arl.nivelRiesgo").value("IV"));
        assertEquals(1, afiliaciones(id));
        con(admin, json(put("/api/usuarios/" + id), participante(n, arl("V", hoy.plusDays(201), hoy.plusDays(500)))))
                .andExpect(jsonPath("$.arl.nivelRiesgo").value("V"));
        assertEquals(2, afiliaciones(id));
        con(admin, json(put("/api/usuarios/" + id), participante(n, arl("V", hoy, hoy.minusDays(1)))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unInstructorDesactivadoOConLicenciaVencidaNoDebeRecibirCursos() throws Exception {
        crear(participante(n, null).replace("ASISTENTE", "INSTRUCTOR")).andExpect(status().isBadRequest());
        String creado = crear(instructor(n, "SST-" + n, LocalDate.now().plusYears(1))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.cuenta.cursosPendientes").value(0))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(creado, "$.cuenta.id");
        int idInstructor = JsonPath.read(creado, "$.cuenta.idInstructor");

        con(admin, json(post("/api/cursos"), curso(idInstructor))).andExpect(status().isCreated());
        con(admin, json(patch("/api/usuarios/" + id + "/estado"), "{\"activo\":false}"))
                .andExpect(jsonPath("$.cursosPendientes").value(1));
        con(admin, json(post("/api/cursos"), curso(idInstructor))).andExpect(status().isConflict());
        con(admin, json(patch("/api/usuarios/" + id + "/estado"), "{\"activo\":true}")).andExpect(status().isOk());
        con(admin, json(put("/api/usuarios/" + id), instructor(n, "SST-" + n, LocalDate.now().minusDays(1))))
                .andExpect(status().isOk());
        con(admin, json(post("/api/cursos"), curso(idInstructor))).andExpect(status().isConflict());
        con(admin, json(put("/api/usuarios/" + id), participante(n, null))).andExpect(status().isConflict());
    }

    @Test
    void laBusquedaDebeFiltrarPorRolTextoYEstado() throws Exception {
        con(admin, get("/api/usuarios?rol=ASISTENTE&tamano=1&pagina=1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.elementos.length()").value(1))
                .andExpect(jsonPath("$.pagina").value(1));
        con(admin, get("/api/usuarios?rol=ASISTENTE&tamano=100"))
                .andExpect(jsonPath("$.elementos[*].rol").value(everyItem(is("ASISTENTE"))));
        for (String texto : new String[]{"maria pe", "MARIA.PEREZ@", "1.000.000.003"}) {
            con(admin, get("/api/usuarios?rol=ASISTENTE").param("buscar", texto))
                    .andExpect(jsonPath("$.total").value(1))
                    .andExpect(jsonPath("$.elementos[0].id").value(3))
                    .andExpect(jsonPath("$.elementos[0].arl.nivelRiesgo").value("V"));
        }
        con(admin, get("/api/usuarios?rol=INSTRUCTOR").param("buscar", "ortega"))
                .andExpect(jsonPath("$.elementos[0].licencia.numero").value("SST-ALT-0001"));
        con(admin, get("/api/usuarios?rol=ASISTENTE&activo=false&buscar=maria pe"))
                .andExpect(jsonPath("$.total").value(0));
        con(admin, get("/api/usuarios?rol=ASISTENTE&buscar=.")).andExpect(status().isOk());
    }

    private interface Peticion {
        ResultActions enviar(int i) throws Exception;
    }

    /** Envia cuatro peticiones al mismo tiempo y devuelve sus codigos de respuesta. */
    private static List<Integer> aLaVez(Peticion peticion) throws Exception {
        ExecutorService hilos = Executors.newFixedThreadPool(4);
        try {
            CountDownLatch salida = new CountDownLatch(1);
            List<Future<Integer>> enviadas = IntStream.range(0, 4).mapToObj(i -> hilos.submit(() -> {
                salida.await();
                return peticion.enviar(i).andReturn().getResponse().getStatus();
            })).toList();
            salida.countDown();
            List<Integer> estados = new ArrayList<>();
            for (Future<Integer> enviada : enviadas) {
                estados.add(enviada.get(20, TimeUnit.SECONDS));
            }
            return estados;
        } finally {
            hilos.shutdownNow();
        }
    }

    private int idDe(int n) {
        return jdbc.queryForObject("select id_usuario from usuario where numero_documento = ?", Integer.class, documento(n));
    }

    private int afiliaciones(int id) {
        return jdbc.queryForObject("select count(*) from afiliacion_arl where id_usuario = ?", Integer.class, id);
    }

    private ResultActions crear(String cuerpo) throws Exception {
        return con(admin, json(post("/api/usuarios"), cuerpo));
    }

    private ResultActions cambiar(String sesion, String actual, String nueva) throws Exception {
        return con(sesion, json(post("/api/auth/clave"),
                "{\"actual\":\"" + actual + "\",\"nueva\":\"" + nueva + "\"}"));
    }

    private ResultActions con(String sesion, MockHttpServletRequestBuilder peticion) throws Exception {
        return mvc.perform(peticion.header("Authorization", sesion));
    }

    private ResultActions entrar(String correo, String clave) throws Exception {
        return mvc.perform(json(post("/api/auth/login"),
                "{\"correo\":\"" + correo + "\",\"clave\":\"" + clave + "\"}"));
    }

    private String token(String correo, String clave) throws Exception {
        return "Bearer " + JsonPath.read(entrar(correo, clave).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.token");
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder peticion, String cuerpo) {
        return peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
    }

    private static String documento(int n) {
        return "9000000" + n;
    }

    private static String correo(int n) {
        return "persona" + n + "@prueba.test";
    }

    private static String persona(String rol, int n, String detalle) {
        return "{\"rol\":\"" + rol + "\",\"tipoDocumento\":\"CC\",\"numeroDocumento\":\"" + documento(n)
                + "\",\"nombre\":\"Persona\",\"apellido\":\"Prueba " + n + "\",\"correo\":\"" + correo(n) + "\""
                + detalle + "}";
    }

    private static String participante(int n, String arl) {
        return persona("ASISTENTE", n, arl == null ? "" : ",\"arl\":" + arl);
    }

    private static String instructor(int n, String licencia, LocalDate vence) {
        return persona("INSTRUCTOR", n, ",\"licencia\":{\"especialidad\":\"ALTURAS\",\"numero\":\"" + licencia
                + "\",\"vencimiento\":\"" + vence + "\"}");
    }

    private static String arl(String nivel, LocalDate inicio, LocalDate fin) {
        return "{\"nombre\":\"ARL Prueba\",\"nivelRiesgo\":\"" + nivel + "\",\"inicio\":\"" + inicio
                + "\",\"fin\":\"" + fin + "\"}";
    }

    private static String curso(int idInstructor) {
        LocalDateTime inicio = LocalDate.now().plusDays(60).atTime(8, 0);
        return "{\"nombreCurso\":\"Curso de prueba\",\"duracionHoras\":8,\"fechaInicio\":\"" + inicio
                + "\",\"fechaFin\":\"" + inicio.plusHours(8) + "\",\"lugar\":\"Aula\",\"cupoMaximo\":10,"
                + "\"idInstructor\":" + idInstructor + "}";
    }
}

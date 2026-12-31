package com.ecm.sigre.preinscripcion;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/** Preinscripcion por enlace y su revision. En los datos de ejemplo el curso 2 es de alturas y el 3 no. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class PreinscripcionApiTest {

    private static final RequestPostProcessor ADMIN = sesion(1, "ADMIN");
    private static final String ARL_V = """
            {"arl": {"nombre": "Prueba", "nivelRiesgo": "V", "inicio": "2020-01-01", "fin": "2099-01-01"}}""";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EntityManager base;

    private static RequestPostProcessor sesion(long id, String rol) {
        return jwt().jwt(j -> j.subject(String.valueOf(id))).authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    private static String solicitud(int idCurso, String documento, String correo) {
        return """
                {"idCurso": %d, "tipoDocumento": "CC", "numeroDocumento": "%s", "nombre": " Ana ", "apellido": "Ruiz",
                 "correo": "%s", "autoriza": true, "versionAutorizacion": "2026-12", "datos": {
                   "fechaNacimiento": "1995-04-10", "telefono": "3000000000", "cargo": "Operaria",
                   "nivelEducativo": "Bachiller", "leeYEscribe": true, "regimen": "CONTRIBUTIVO", "arl": "ARL prueba",
                   "eps": "EPS prueba", "contactoEmergencia": "Luis", "telefonoEmergencia": "3000000001"}}
                """.formatted(idCurso, documento, correo);
    }

    private ResultActions enviar(String cuerpo) throws Exception {
        return mvc.perform(post("/api/publico/preinscripciones").contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo));
    }

    private ResultActions listar(String estado) throws Exception {
        base.flush();
        base.clear();
        return mvc.perform(get("/api/preinscripciones").param("estado", estado).with(ADMIN));
    }

    /** Envia una solicitud y devuelve su id. */
    private int solicitar(int idCurso, String documento, String correo) throws Exception {
        enviar(solicitud(idCurso, documento, correo)).andExpect(status().isNoContent());
        return JsonPath.read(listar("PENDIENTE").andReturn().getResponse().getContentAsString(),
                "$.elementos[-1].id");
    }

    private ResultActions revisar(int id, String accion, String cuerpo) throws Exception {
        return mvc.perform(post("/api/preinscripciones/" + id + "/" + accion).with(ADMIN)
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    @Test
    void sinSesionSoloDebeVerLosCursosAbiertosSinDatosInternos() throws Exception {
        mvc.perform(get("/api/publico/cursos")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(3))
                .andExpect(jsonPath("$[0].conCupo").value(true))
                .andExpect(jsonPath("$[0].inscritos").doesNotExist());
        mvc.perform(get("/api/publico/autorizacion-datos")).andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("2026-12"));
        mvc.perform(get("/api/preinscripciones")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/publico/preinscripciones")).andExpect(status().isUnauthorized());
    }

    @Test
    void soloLaAdministracionDebeRevisar() throws Exception {
        for (String rol : new String[]{"INSTRUCTOR", "ASISTENTE"}) {
            mvc.perform(get("/api/preinscripciones").with(sesion(3, rol))).andExpect(status().isForbidden());
            mvc.perform(post("/api/preinscripciones/1/aprobar").with(sesion(3, rol))
                    .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
            mvc.perform(post("/api/preinscripciones/1/rechazar").with(sesion(3, rol))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\": \"x\"}"))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(get("/api/preinscripciones").with(sesion(1, "COORDINADOR"))).andExpect(status().isOk());
    }

    @Test
    void aprobarDebeCrearLaCuentaLaInscripcionYLaFicha() throws Exception {
        int id = solicitar(2, "1.000.000.050", "Ana.Ruiz@correo.com");
        listar("PENDIENTE")
                .andExpect(jsonPath("$.elementos[0].nombre").value("Ana"))
                .andExpect(jsonPath("$.elementos[0].numeroDocumento").value("1000000050"))
                .andExpect(jsonPath("$.elementos[0].requiereArl").value(true))
                .andExpect(jsonPath("$.elementos[0].cuentaExistente").isEmpty())
                .andExpect(jsonPath("$.elementos[0].datos.cargo").value("Operaria"));

        String respuesta = revisar(id, "aprobar", ARL_V).andExpect(status().isOk())
                .andExpect(jsonPath("$.cuentaNueva.claveTemporal").isNotEmpty())
                .andExpect(jsonPath("$.cuentaNueva.cuenta.correo").value("ana.ruiz@correo.com"))
                .andExpect(jsonPath("$.cuentaNueva.cuenta.arl.nivelRiesgo").value("V"))
                .andReturn().getResponse().getContentAsString();
        int inscripcion = JsonPath.read(respuesta, "$.idInscripcion");
        mvc.perform(get("/api/inscripciones/" + inscripcion + "/ficha").with(ADMIN)).andExpect(status().isOk())
                .andExpect(jsonPath("$.eps").value("EPS prueba"))
                .andExpect(jsonPath("$.fechaNacimiento").value("1995-04-10"))
                .andExpect(jsonPath("$.saludRegistrada").value(false));

        listar("PENDIENTE").andExpect(jsonPath("$.total").value(0));
        listar("APROBADA").andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elementos[0].datos").isEmpty());
        revisar(id, "aprobar", ARL_V).andExpect(status().isConflict());
        revisar(id, "rechazar", "{\"motivo\": \"tarde\"}").andExpect(status().isConflict());
    }

    @Test
    void siYaTieneCuentaDebeUsarlaSinCambiarSusDatos() throws Exception {
        int id = solicitar(3, "1000000006", "otro@correo.com");
        listar("PENDIENTE")
                .andExpect(jsonPath("$.elementos[0].cuentaExistente.nombre").value("Diana Patricia Mora"));
        revisar(id, "aprobar", "{}").andExpect(status().isOk()).andExpect(jsonPath("$.cuentaNueva").isEmpty());
        base.flush();
        assertEquals("diana.mora@correo.com", base.createNativeQuery(
                "select email from usuario where numero_documento = '1000000006'").getSingleResult());
    }

    @Test
    void debeRenovarLaArlDeUnaCuentaExistente() throws Exception {
        int id = solicitar(2, "1000000006", "diana.mora@correo.com");
        revisar(id, "aprobar", ARL_V).andExpect(status().isOk());
    }

    @Test
    void sinLaArlExigidaNoDebeAprobar() throws Exception {
        int id = solicitar(2, "1000000051", "eva@correo.com");
        revisar(id, "aprobar", "{}").andExpect(status().isUnprocessableEntity());
        revisar(id, "aprobar", ARL_V.replace("2099", "2019")).andExpect(status().isBadRequest());
    }

    @Test
    void noDebeAprobarConElDocumentoDelPersonalNiConElCorreoDeOtraPersona() throws Exception {
        int personal = solicitar(3, "1000000002", "x@correo.com");
        revisar(personal, "aprobar", "{}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("personal")));
        int correoAjeno = solicitar(3, "1000000052", "juan.gomez@correo.com");
        revisar(correoAjeno, "aprobar", "{}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("correo")));
    }

    @Test
    void repetirLaSolicitudNoDebeDuplicarlaNiRevelarNada() throws Exception {
        solicitar(3, "1000000053", "eva@correo.com");
        enviar(solicitud(3, "1.000.000.053", "otra@correo.com")).andExpect(status().isNoContent())
                .andExpect(content().string(""));
        listar("PENDIENTE").andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elementos[0].correo").value("eva@correo.com"));
    }

    @Test
    void rechazarDebeGuardarElMotivoYBorrarLosDatosDeLaFicha() throws Exception {
        int id = solicitar(3, "1000000054", "eva@correo.com");
        revisar(id, "rechazar", "{\"motivo\": \" \"}").andExpect(status().isBadRequest());
        revisar(id, "rechazar", "{\"motivo\": \"Documento ilegible\"}").andExpect(status().isNoContent());
        listar("RECHAZADA").andExpect(jsonPath("$.elementos[0].motivoRechazo").value("Documento ilegible"))
                .andExpect(jsonPath("$.elementos[0].datos").isEmpty());
        base.flush();
        assertEquals(0L, ((Number) base.createNativeQuery(
                "select count(*) from preinscripcion where datos_ficha is not null").getSingleResult()).longValue());
        enviar(solicitud(3, "1000000054", "eva@correo.com")).andExpect(status().isNoContent());
        listar("PENDIENTE").andExpect(jsonPath("$.total").value(1));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "\"autoriza\": true | \"autoriza\": false | 400",
        "\"autoriza\": true, |  | 400",
        "\"numeroDocumento\": \"1000000055\" | \"numeroDocumento\": \"...\" | 400",
        "\"telefono\": \"3000000000\" | \"telefono\": \"abc\" | 400",
        "\"eps\": \"EPS prueba\" | \"eps\": \"\" | 400",
        "\"versionAutorizacion\": \"2026-12\" | \"versionAutorizacion\": \"vieja\" | 409",
        "\"idCurso\": 3 | \"idCurso\": 1 | 409",
        "\"idCurso\": 3 | \"idCurso\": 999 | 409"
    })
    void debeRechazarSolicitudesQueNoCumplen(String campo, String cambio, int esperado) throws Exception {
        String cuerpo = solicitud(3, "1000000055", "eva@correo.com");
        enviar(cuerpo.replace(campo, cambio == null ? "" : cambio)).andExpect(status().is(esperado));
        listar("PENDIENTE").andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void unCursoSinCuposNoDebeRecibirSolicitudes() throws Exception {
        base.createNativeQuery("update curso_evento set cupo_maximo = 0 where id_curso = 3").executeUpdate();
        base.clear();
        mvc.perform(get("/api/publico/cursos")).andExpect(jsonPath("$[0].conCupo").value(false));
        enviar(solicitud(3, "1000000056", "eva@correo.com")).andExpect(status().isConflict());
    }

    @Test
    void debeBuscarPorNombreCursoODocumento() throws Exception {
        solicitar(3, "1000000057", "eva@correo.com");
        for (String texto : new String[]{"ana ruiz", "seguridad", "1.000.000.057"}) {
            mvc.perform(get("/api/preinscripciones").param("buscar", texto).with(ADMIN))
                    .andExpect(jsonPath("$.total").value(1));
        }
        mvc.perform(get("/api/preinscripciones").param("buscar", "nadie").with(ADMIN))
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void debeLimitarLosEnviosDeUnaMismaDireccion() throws Exception {
        RequestPostProcessor origen = p -> {
            p.setRemoteAddr("203.0.113.77");
            return p;
        };
        for (int i = 0; i <= 40; i++) {
            mvc.perform(post("/api/publico/preinscripciones").with(origen).contentType(MediaType.APPLICATION_JSON)
                    .content(solicitud(3, "1000000058", "eva@correo.com")))
                    .andExpect(status().is(i < 40 ? 204 : 429));
        }
        listar("PENDIENTE").andExpect(jsonPath("$.total").value(1));
    }
}

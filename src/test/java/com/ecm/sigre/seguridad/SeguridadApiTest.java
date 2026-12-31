package com.ecm.sigre.seguridad;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Pruebas del inicio de sesion y de los permisos por rol, con tokens reales y los datos de demostracion. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class SeguridadApiTest {

    private static final long MARIA = 3;
    private static final long JUAN = 4;

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    private String login(String correo, String clave) {
        return "{\"correo\":\"" + correo + "\",\"clave\":\"" + clave + "\"}";
    }

    private String token(String correo) throws Exception {
        String cuerpo = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login(correo, "Sigre2026*")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(cuerpo, "$.token");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/cursos", "/api/participantes", "/api/certificaciones", "/api/empresas",
            "/api/usuarios/3/inscripciones", "/api/usuarios/3/certificaciones", "/api/usuarios/3/arl"})
    void sinSesionDebeResponder401(String ruta) throws Exception {
        mvc.perform(get(ruta)).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/participantes", "/api/certificaciones", "/api/certificaciones/1", "/api/empresas",
            "/api/participantes/1/certificaciones", "/api/cursos/1/inscripciones"})
    void unAsistenteNoDebeVerElRegistro(String ruta) throws Exception {
        mvc.perform(get(ruta).header("Authorization", token("maria.perez@correo.com")))
                .andExpect(status().isForbidden());
    }

    @Test
    void unAsistenteSoloDebeVerSusPropiosDatos() throws Exception {
        String maria = token("maria.perez@correo.com");
        for (String recurso : new String[]{"inscripciones", "certificaciones", "arl"}) {
            mvc.perform(get("/api/usuarios/" + MARIA + "/" + recurso).header("Authorization", maria))
                    .andExpect(status().isOk());
            mvc.perform(get("/api/usuarios/" + JUAN + "/" + recurso).header("Authorization", maria))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void unAsistenteNoDebeInscribirNiCancelarPorOtro() throws Exception {
        String maria = token("maria.perez@correo.com");
        mvc.perform(post("/api/cursos/3/inscripciones").header("Authorization", maria)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"idUsuario\":" + JUAN + "}"))
                .andExpect(status().isForbidden());
        // La inscripcion 2 es de Juan
        mvc.perform(patch("/api/inscripciones/2/cancelar").header("Authorization", maria))
                .andExpect(status().isForbidden());
    }

    @Test
    void elAdministradorDebeVerElRegistroYElInstructorNo() throws Exception {
        mvc.perform(get("/api/participantes").header("Authorization", token("admin@ecm.com")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/participantes").header("Authorization", token("instructor@ecm.com")))
                .andExpect(status().isForbidden());
    }

    @Test
    void elLoginDebeIndicarElRegistroDeInstructorSoloAQuienLoTiene() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("instructor@ecm.com", "Sigre2026*")))
                .andExpect(jsonPath("$.idInstructor").value(1));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("admin@ecm.com", "Sigre2026*")))
                .andExpect(jsonPath("$.idInstructor").isEmpty());
    }

    @Test
    void unTokenAlteradoDebeResponder401() throws Exception {
        String t = token("admin@ecm.com");
        String[] partes = t.split("\\.");
        String otro = token("maria.perez@correo.com").split("\\.")[1];
        mvc.perform(get("/api/participantes").header("Authorization", partes[0] + "." + otro + "." + partes[2]))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cincoClavesIncorrectasDebenBloquearElCorreo() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content(login("diana.mora@correo.com", "incorrecta")))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.detail").value("Correo o clave incorrectos"));
        }
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("diana.mora@correo.com", "Sigre2026*")))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void desactivarOCambiarElRolDebeTenerEfectoInmediato() throws Exception {
        String luis = token("luis.torres@correo.com");
        mvc.perform(get("/api/participantes").header("Authorization", luis)).andExpect(status().isForbidden());
        Integer rol = jdbc.queryForObject("select id_rol from usuario where id_usuario = 5", Integer.class);
        try {
            jdbc.update("update usuario set id_rol = (select id_rol from rol where nombre_rol = 'COORDINADOR') "
                    + "where id_usuario = 5");
            mvc.perform(get("/api/participantes").header("Authorization", luis)).andExpect(status().isOk());
            jdbc.update("update usuario set activo = false where id_usuario = 5");
            mvc.perform(get("/api/cursos").header("Authorization", luis)).andExpect(status().isUnauthorized());
        } finally {
            jdbc.update("update usuario set activo = true, id_rol = ? where id_usuario = 5", rol);
        }
    }

    @Test
    void elInstructorSoloDebeEntrarASusCursos() throws Exception {
        // El curso 1 y la inscripcion 1 son del instructor de la cuenta 2; Diana (6) no esta en sus cursos
        RequestPostProcessor suyo = instructor(2);
        RequestPostProcessor otro = instructor(99);
        mvc.perform(get("/api/cursos/1/inscripciones").with(suyo)).andExpect(status().isOk());
        mvc.perform(get("/api/cursos/1/inscripciones").with(otro)).andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios/" + MARIA + "/arl").with(suyo)).andExpect(status().isOk());
        mvc.perform(get("/api/usuarios/" + MARIA + "/arl").with(otro)).andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios/6/arl").with(suyo)).andExpect(status().isForbidden());
        mvc.perform(json(post("/api/inscripciones/1/evaluacion"), "{\"notaTeorica\":9,\"notaPractica\":9}").with(otro))
                .andExpect(status().isForbidden());
        String qr = "{\"codigoQr\":\"SIGRE-INS-1-" + MARIA + "\"}";
        mvc.perform(json(post("/api/asistencias"), qr).with(otro)).andExpect(status().isForbidden());
        mvc.perform(json(post("/api/asistencias"), "{\"codigoQr\":\"no es un codigo\"}").with(suyo))
                .andExpect(status().isBadRequest());
    }

    @Test
    void lasVerificacionesPublicasDebenTenerLimitePorOrigen() throws Exception {
        for (int i = 0; i < LimiteConsultaPublica.CONSULTAS_POR_ORIGEN; i++) {
            mvc.perform(get("/api/certificados/NO-" + i + "/verificacion").with(desde("10.0.0.1")))
                    .andExpect(status().isNotFound());
        }
        mvc.perform(get("/api/certificados/NO/verificacion").with(desde("10.0.0.1")))
                .andExpect(status().isTooManyRequests());
        mvc.perform(get("/api/certificados/NO/verificacion").with(desde("10.0.0.2")))
                .andExpect(status().isNotFound());
    }

    @Test
    void probarNumerosContraUnDocumentoDebeBloquearseAunqueCambieElOrigen() throws Exception {
        for (int i = 0; i < LimiteConsultaPublica.FALLOS_POR_DOCUMENTO; i++) {
            mvc.perform(json(post("/api/certificaciones/verificacion"), verificacion(i, "1000000999"))
                    .with(desde("10.0.1." + i))).andExpect(status().isNotFound());
        }
        mvc.perform(json(post("/api/certificaciones/verificacion"), verificacion(50, "1.000.000.999"))
                .with(desde("10.0.1.50"))).andExpect(status().isTooManyRequests());
    }

    private static String verificacion(int numero, String documento) {
        return "{\"numeroRegistro\":\"ECM" + numero + "\",\"numeroDocumento\":\"" + documento + "\"}";
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder peticion, String cuerpo) {
        return peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
    }

    private static RequestPostProcessor instructor(long id) {
        return jwt().jwt(j -> j.subject(String.valueOf(id))).authorities(new SimpleGrantedAuthority("ROLE_INSTRUCTOR"));
    }

    private static RequestPostProcessor desde(String ip) {
        return peticion -> {
            peticion.setRemoteAddr(ip);
            return peticion;
        };
    }
}

package com.ecm.sigre.ficha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

/** Quien declara consumo en las ultimas 24 horas no se admite. Maria (3) esta inscrita en el curso en curso (1). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class DeclaracionConsumoApiTest {

    private static final String FICHA = "/api/inscripciones/1/ficha";
    private static final String SALUD = FICHA + "/salud";
    private static final String DATOS = """
            {"fechaNacimiento":"1990-05-10","telefono":"300 000 0000","cargo":"AUXILIAR","nivelEducativo":"TECNICO",
             "leeYEscribe":true,"regimen":"CONTRIBUTIVO","arl":"ARL FICTICIA","eps":"EPS FICTICIA",
             "contactoEmergencia":"CONTACTO FICTICIO","telefonoEmergencia":"3010000000"}""";
    private static final String AUTORIZADO = "{\"autoriza\":true,\"versionAutorizacion\":\"2026-12\"}";

    private static final RequestPostProcessor MARIA = sesion(3, "ASISTENTE");
    private static final RequestPostProcessor INSTRUCTOR = sesion(2, "INSTRUCTOR");
    private static final RequestPostProcessor ADMIN = sesion(1, "ADMIN");

    @Autowired
    private MockMvc mvc;

    private static RequestPostProcessor sesion(long id, String rol) {
        return jwt().jwt(j -> j.subject(String.valueOf(id))).authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    private ResultActions enviar(MockHttpServletRequestBuilder peticion, String cuerpo, RequestPostProcessor quien)
            throws Exception {
        return mvc.perform(peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo).with(quien));
    }

    private void autorizarSalud() throws Exception {
        enviar(put(FICHA), DATOS, MARIA).andExpect(status().isOk());
        enviar(put(SALUD), AUTORIZADO, MARIA).andExpect(status().isOk());
    }

    private ResultActions declarar(boolean alcohol, boolean sustancias, RequestPostProcessor quien) throws Exception {
        return enviar(put(SALUD + "/consumo"),
                "{\"alcohol\":" + alcohol + ",\"sustancias\":" + sustancias + "}", quien);
    }

    private ResultActions leerQr(RequestPostProcessor quien) throws Exception {
        return enviar(post("/api/asistencias"), "{\"codigoQr\":\"SIGRE-INS-1-3\"}", quien);
    }

    @Test
    void sinConsumoDebePoderIngresar() throws Exception {
        autorizarSalud();
        declarar(false, false, MARIA).andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoDeclaracion").value("ADMITIDO"))
                .andExpect(jsonPath("$.declaradoPorPersonal").value(false));
        leerQr(INSTRUCTOR).andExpect(status().isOk()).andExpect(jsonPath("$.asistencia").isNotEmpty());
    }

    @Test
    void elInstructorNoDebeDistinguirSiDeclaroConsumoOSiNoHaRespondido() throws Exception {
        String sinResponder = leerQr(INSTRUCTOR).andExpect(status().isConflict())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        autorizarSalud();
        declarar(false, true, MARIA).andExpect(jsonPath("$.estadoDeclaracion").value("NO_ADMITIDO"));
        String conConsumo = leerQr(INSTRUCTOR).andExpect(status().isConflict())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertEquals(sinResponder, conConsumo);
        assertFalse(conConsumo.toLowerCase().matches("(?s).*(consum|alcohol|sustancia|salud).*"));
    }

    @Test
    void elParticipanteNoDebeCambiarNiBorrarSuDeclaracionParaIngresar() throws Exception {
        autorizarSalud();
        declarar(true, false, MARIA).andExpect(status().isOk());
        declarar(false, false, MARIA).andExpect(status().isConflict());
        mvc.perform(delete(SALUD).with(MARIA)).andExpect(status().isConflict());
        // Guardar otra vez la ficha tampoco la cambia, aunque se envien las respuestas
        enviar(put(SALUD), AUTORIZADO.replace("}", ",\"consumioAlcohol24h\":false,\"consumioSustancias24h\":false}"),
                MARIA).andExpect(status().isOk())
                .andExpect(jsonPath("$.consumioAlcohol24h").value(true))
                .andExpect(jsonPath("$.estadoDeclaracion").value("NO_ADMITIDO"));
        leerQr(INSTRUCTOR).andExpect(status().isConflict());
    }

    @Test
    void laAdministracionDebePoderCorregirla() throws Exception {
        autorizarSalud();
        declarar(true, false, MARIA).andExpect(status().isOk());
        leerQr(ADMIN).andExpect(status().isConflict());
        declarar(false, false, ADMIN).andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoDeclaracion").value("ADMITIDO"))
                .andExpect(jsonPath("$.declaradoPorPersonal").value(true));
        leerQr(INSTRUCTOR).andExpect(status().isOk());
    }

    @Test
    void laAdministracionDebePoderRecibirAQuienNoUsaLaAplicacion() throws Exception {
        leerQr(ADMIN).andExpect(status().isOk());
    }

    @Test
    void borrarLosDatosNoDebeQuitarElBloqueoTampocoALaAdministracion() throws Exception {
        autorizarSalud();
        declarar(true, false, MARIA).andExpect(status().isOk());
        mvc.perform(delete(SALUD).with(ADMIN)).andExpect(status().isConflict());
        leerQr(ADMIN).andExpect(status().isConflict());
    }

    @Test
    void declararConsumoDespuesDeIngresarDebeAnularLaAsistencia() throws Exception {
        autorizarSalud();
        declarar(false, false, MARIA).andExpect(status().isOk());
        leerQr(INSTRUCTOR).andExpect(status().isOk());
        declarar(true, false, MARIA).andExpect(status().isOk());
        mvc.perform(get("/api/usuarios/3/inscripciones").with(MARIA))
                .andExpect(jsonPath("$[?(@.id == 1 && @.asistencia == null)]").isNotEmpty());
        enviar(post("/api/inscripciones/1/evaluacion"), "{\"notaTeorica\":9,\"notaPractica\":9}", INSTRUCTOR)
                .andExpect(status().isUnprocessableEntity());
        // Si fue un error, administracion la corrige y se registra de nuevo
        declarar(false, false, ADMIN).andExpect(status().isOk());
        leerQr(INSTRUCTOR).andExpect(status().isOk());
    }

    @Test
    void conNotasRegistradasNoDebeAnularLaAsistencia() throws Exception {
        autorizarSalud();
        declarar(false, false, MARIA).andExpect(status().isOk());
        leerQr(INSTRUCTOR).andExpect(status().isOk());
        enviar(post("/api/inscripciones/1/evaluacion"), "{\"notaTeorica\":9,\"notaPractica\":9}", INSTRUCTOR)
                .andExpect(status().isOk());
        declarar(true, false, MARIA).andExpect(status().isOk());
        mvc.perform(get("/api/usuarios/3/inscripciones").with(MARIA))
                .andExpect(jsonPath("$[?(@.id == 1 && @.asistencia != null)]").isNotEmpty());
    }

    @Test
    void despuesDeDeclararQueNoDebePoderDeclararQueSi() throws Exception {
        autorizarSalud();
        declarar(false, false, MARIA).andExpect(status().isOk());
        declarar(true, false, MARIA).andExpect(jsonPath("$.estadoDeclaracion").value("NO_ADMITIDO"));
    }

    @Test
    void debeExigirAutorizacionRespuestasCompletasYPermiso() throws Exception {
        declarar(false, false, MARIA).andExpect(status().isNotFound());
        autorizarSalud();
        mvc.perform(get(SALUD).with(MARIA)).andExpect(jsonPath("$.estadoDeclaracion").value("PENDIENTE"));
        enviar(put(SALUD + "/consumo"), "{\"alcohol\":false}", MARIA).andExpect(status().isBadRequest());
        declarar(false, false, sesion(4, "ASISTENTE")).andExpect(status().isForbidden());
        declarar(false, false, INSTRUCTOR).andExpect(status().isForbidden());
    }
}

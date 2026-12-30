package com.ecm.sigre.seguridad;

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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Pruebas del inicio de sesion y de los permisos por rol, con tokens reales y los datos de demostracion. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class SeguridadApiTest {

    private static final long MARIA = 3;
    private static final long JUAN = 4;

    @Autowired
    private MockMvc mvc;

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
}

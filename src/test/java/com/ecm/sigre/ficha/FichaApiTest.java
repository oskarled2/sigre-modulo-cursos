package com.ecm.sigre.ficha;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecm.sigre.cursos.model.CursoEvento;
import com.ecm.sigre.cursos.model.EstadoInscripcion;
import com.ecm.sigre.cursos.model.Inscripcion;
import com.ecm.sigre.cursos.repository.CursoEventoRepository;
import com.ecm.sigre.cursos.repository.InscripcionRepository;
import com.ecm.sigre.registro.model.ProgramaFormacion;
import com.ecm.sigre.usuarios.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import org.springframework.transaction.annotation.Transactional;

/** Ficha de inscripcion: permisos, autorizacion de datos de salud y requisitos. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class FichaApiTest {

    private static final String FICHA = """
            {"fechaNacimiento":"1990-05-10","telefono":"300 000 0000","empresa":"EMPRESA FICTICIA","cargo":"AUXILIAR",
             "sector":"INDUSTRIAL","nivelEducativo":"TECNICO","leeYEscribe":true,"regimen":"CONTRIBUTIVO",
             "arl":"SURA","eps":"EPS FICTICIA","contactoEmergencia":"CONTACTO FICTICIO",
             "telefonoEmergencia":"3010000000"}""";
    private static final String SALUD = """
            {"autoriza":true,"versionAutorizacion":"2026-12","grupoSanguineo":"O","factorRh":"+",
             "tieneAlergias":true,"alergias":"Penicilina","tomaMedicamentos":false,"examenMedicoApto":true}""";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager em;
    @Autowired
    private InscripcionRepository inscripciones;
    @Autowired
    private CursoEventoRepository cursos;
    @Autowired
    private UsuarioRepository usuarios;

    private CursoEvento curso;
    private String ruta;

    /** Maria (usuario 3) inscrita en un curso de reentrenamiento que no ha iniciado. */
    @BeforeEach
    void inscribir() {
        curso = cursos.findAll().stream().filter(c -> c.getNombre().startsWith("Reentrenamiento")).findFirst()
                .orElseThrow();
        Inscripcion i = new Inscripcion();
        i.setUsuario(usuarios.findById(3L).orElseThrow());
        i.setCursoEvento(curso);
        i.setEstado(EstadoInscripcion.PAGADO);
        ruta = "/api/inscripciones/" + inscripciones.save(i).getId() + "/ficha";
    }

    private static RequestPostProcessor sesion(long id, String rol) {
        return jwt().jwt(j -> j.subject(String.valueOf(id))).authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    private static MockHttpServletRequestBuilder enviar(String ruta, String cuerpo) {
        return put(ruta).contentType(MediaType.APPLICATION_JSON).content(cuerpo);
    }

    private void llenarTodo() throws Exception {
        mvc.perform(enviar(ruta, FICHA).with(sesion(3, "ASISTENTE"))).andExpect(status().isOk());
        mvc.perform(enviar(ruta + "/salud", SALUD).with(sesion(3, "ASISTENTE"))).andExpect(status().isOk());
    }

    @Test
    void soloElDuenoYLaAdministracionDebenVerLosDatosDeSalud() throws Exception {
        llenarTodo();
        mvc.perform(get(ruta + "/salud").with(sesion(3, "ASISTENTE"))).andExpect(status().isOk());
        mvc.perform(get(ruta + "/salud").with(sesion(1, "ADMIN"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.alergias").value("Penicilina"));
        mvc.perform(get(ruta + "/salud").with(sesion(9, "COORDINADOR"))).andExpect(status().isOk());
        for (String r : new String[]{ruta, ruta + "/salud"}) {
            mvc.perform(get(r)).andExpect(status().isUnauthorized());
            mvc.perform(get(r).with(sesion(2, "INSTRUCTOR"))).andExpect(status().isForbidden());
            mvc.perform(get(r).with(sesion(4, "ASISTENTE"))).andExpect(status().isForbidden());
        }
        mvc.perform(enviar(ruta + "/salud", SALUD).with(sesion(4, "ASISTENTE"))).andExpect(status().isForbidden());
        mvc.perform(delete(ruta + "/salud").with(sesion(2, "INSTRUCTOR"))).andExpect(status().isForbidden());
    }

    @Test
    void laFichaNoDebeIncluirDatosDeSalud() throws Exception {
        llenarTodo();
        mvc.perform(get(ruta).with(sesion(3, "ASISTENTE")))
                .andExpect(jsonPath("$.saludRegistrada").value(true))
                .andExpect(jsonPath("$.alergias").doesNotExist())
                .andExpect(jsonPath("$.grupoSanguineo").doesNotExist());
    }

    @Test
    void laBaseDeDatosNoDebeGuardarLosDatosDeSaludALaVista() throws Exception {
        llenarTodo();
        em.flush();
        String fila = jdbc.queryForMap("select * from ficha_salud").toString();
        assertTrue(fila.contains("1:"));
        assertFalse(fila.contains("Penicilina"));
    }

    @Test
    void sinAutorizacionNoDebeGuardarDatosDeSalud() throws Exception {
        mvc.perform(enviar(ruta, FICHA).with(sesion(3, "ASISTENTE"))).andExpect(status().isOk());
        for (String cuerpo : new String[]{SALUD.replace("\"autoriza\":true", "\"autoriza\":false"),
                SALUD.replace("\"autoriza\":true,", "")}) {
            mvc.perform(enviar(ruta + "/salud", cuerpo).with(sesion(3, "ASISTENTE")))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(enviar(ruta + "/salud", SALUD.replace("2026-12", "vieja")).with(sesion(3, "ASISTENTE")))
                .andExpect(status().isConflict());
        mvc.perform(get(ruta).with(sesion(3, "ASISTENTE"))).andExpect(jsonPath("$.saludRegistrada").value(false));
    }

    @Test
    void debePedirElDetalleDeLasAlergias() throws Exception {
        mvc.perform(enviar(ruta, FICHA).with(sesion(3, "ASISTENTE")));
        mvc.perform(enviar(ruta + "/salud", SALUD.replace("Penicilina", " ")).with(sesion(3, "ASISTENTE")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.detalleAlergias").value("Escribe cuales alergias, o deja el campo vacio si no tiene"));
    }

    @Test
    void noDebeAceptarRespuestasContradictoriasNiTelefonosLargos() throws Exception {
        mvc.perform(enviar(ruta, FICHA.replace("300 000 0000", "+12345678901234567890")).with(sesion(3, "ASISTENTE")))
                .andExpect(status().isBadRequest());
        mvc.perform(enviar(ruta, FICHA).with(sesion(3, "ASISTENTE"))).andExpect(status().isOk());
        mvc.perform(enviar(ruta + "/salud", SALUD.replace("\"tieneAlergias\":true", "\"tieneAlergias\":false"))
                .with(sesion(3, "ASISTENTE"))).andExpect(status().isBadRequest());
    }

    @Test
    void corregirDatosNoDebeCambiarLaAutorizacionDelParticipante() throws Exception {
        llenarTodo();
        mvc.perform(enviar(ruta + "/salud", "{\"grupoSanguineo\":\"A\",\"factorRh\":\"-\"}").with(sesion(1, "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grupoSanguineo").value("A"))
                .andExpect(jsonPath("$.medioAutorizacion").value("APLICACION"))
                .andExpect(jsonPath("$.versionAutorizacion").value("2026-12"));
    }

    @Test
    void transcribirUnFormatoDebeExigirYGuardarLaFechaDeLaFirma() throws Exception {
        mvc.perform(enviar(ruta, FICHA).with(sesion(1, "ADMIN"))).andExpect(status().isOk());
        mvc.perform(enviar(ruta + "/salud", SALUD).with(sesion(1, "ADMIN"))).andExpect(status().isBadRequest());
        String firmado = SALUD.replace("\"autoriza\":true", "\"autoriza\":true,\"fechaFirma\":\"2026-01-15\"");
        mvc.perform(enviar(ruta + "/salud", firmado.replace("2026-01-15", "2999-01-15")).with(sesion(1, "ADMIN")))
                .andExpect(status().isBadRequest());
        mvc.perform(enviar(ruta + "/salud", firmado).with(sesion(1, "ADMIN"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.medioAutorizacion").value("FORMATO_FIRMADO"))
                .andExpect(jsonPath("$.fechaAutorizacion").value("2026-01-15T00:00:00"))
                .andExpect(jsonPath("$.fechaRegistro").isNotEmpty());
    }

    @Test
    void losRequisitosDebenSalirDelProgramaDelCursoYNoDelNombre() throws Exception {
        llenarTodo();
        curso.setPrograma(ProgramaFormacion.CONFINADOS);
        mvc.perform(get(ruta).with(sesion(1, "ADMIN")))
                .andExpect(jsonPath("$.programa").value("CONFINADOS"))
                .andExpect(jsonPath("$.requisitos.length()").value(7))
                .andExpect(jsonPath("$.requisitos[2].codigo").value("APTITUD_MEDICA_CONFINADOS"));
        curso.setPrograma(null);
        mvc.perform(get(ruta).with(sesion(1, "ADMIN"))).andExpect(jsonPath("$.requisitos.length()").value(0));
        mvc.perform(enviar(ruta + "/requisitos", "{\"entregados\":[\"LECTOESCRITURA\"]}").with(sesion(1, "ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void marcarDocumentosDebeActualizarLaFecha() throws Exception {
        llenarTodo();
        em.flush();
        jdbc.update("update ficha_inscripcion set fecha_actualizacion = '2020-01-01 00:00:00'");
        em.clear();
        mvc.perform(enviar(ruta + "/requisitos", "{\"entregados\":[\"LECTOESCRITURA\"]}").with(sesion(1, "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fechaActualizacion", not(startsWith("2020"))));
    }

    @Test
    void retirarLaAutorizacionDebeBorrarLosDatosYConservarLaFicha() throws Exception {
        llenarTodo();
        mvc.perform(delete(ruta + "/salud").with(sesion(3, "ASISTENTE"))).andExpect(status().isNoContent());
        mvc.perform(get(ruta + "/salud").with(sesion(1, "ADMIN"))).andExpect(status().isNotFound());
        mvc.perform(get(ruta).with(sesion(3, "ASISTENTE"))).andExpect(status().isOk());
        em.flush();
        assertEquals(0, jdbc.queryForObject("select count(*) from ficha_salud", Integer.class));
    }

    @Test
    void soloLaAdministracionDebeMarcarRequisitosDelPrograma() throws Exception {
        llenarTodo();
        String documento = "{\"entregados\":[\"DOCUMENTO_IDENTIDAD\"]}";
        mvc.perform(enviar(ruta + "/requisitos", documento).with(sesion(3, "ASISTENTE")))
                .andExpect(status().isForbidden());
        mvc.perform(enviar(ruta + "/requisitos", documento).with(sesion(1, "ADMIN"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.requisitos.length()").value(7))
                .andExpect(jsonPath("$.requisitos[0].entregado").value(true))
                .andExpect(jsonPath("$.requisitos[1].entregado").value(false));
        mvc.perform(enviar(ruta + "/requisitos", "{\"entregados\":[\"ENTRANTE_Y_VIGIA\"]}").with(sesion(1, "ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unaInscripcionCanceladaNoDebeAceptarFicha() throws Exception {
        llenarTodo();
        mvc.perform(patch(ruta.replace("/ficha", "/cancelar")).with(sesion(3, "ASISTENTE")))
                .andExpect(status().isOk());
        mvc.perform(enviar(ruta, FICHA).with(sesion(3, "ASISTENTE"))).andExpect(status().isConflict());
        mvc.perform(enviar(ruta + "/salud", SALUD).with(sesion(3, "ASISTENTE"))).andExpect(status().isConflict());
        mvc.perform(enviar(ruta + "/requisitos", "{\"entregados\":[]}").with(sesion(1, "ADMIN")))
                .andExpect(status().isConflict());
        // Aunque este cancelada, el participante puede retirar sus datos de salud
        mvc.perform(delete(ruta + "/salud").with(sesion(3, "ASISTENTE"))).andExpect(status().isNoContent());
    }

    @Test
    void eliminarElCursoDebeBorrarLaFichaYLaSalud() throws Exception {
        llenarTodo();
        mvc.perform(enviar(ruta + "/requisitos", "{\"entregados\":[\"LECTOESCRITURA\"]}").with(sesion(1, "ADMIN")));
        em.flush();
        em.clear();
        mvc.perform(delete("/api/cursos/" + curso.getId()).with(sesion(1, "ADMIN"))).andExpect(status().isNoContent());
        em.flush();
        for (String tabla : new String[]{"ficha_inscripcion", "ficha_salud", "ficha_requisito"}) {
            assertEquals(0, jdbc.queryForObject("select count(*) from " + tabla, Integer.class), tabla);
        }
    }
}

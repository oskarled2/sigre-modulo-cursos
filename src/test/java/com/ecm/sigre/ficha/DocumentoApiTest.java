package com.ecm.sigre.ficha;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecm.sigre.cursos.model.CursoEvento;
import com.ecm.sigre.cursos.model.EstadoInscripcion;
import com.ecm.sigre.cursos.model.Inscripcion;
import com.ecm.sigre.cursos.repository.CursoEventoRepository;
import com.ecm.sigre.cursos.repository.InscripcionRepository;
import com.ecm.sigre.usuarios.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

/** Carga y revision de documentos de la ficha. Maria (usuario 3) esta inscrita en un curso de alturas. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class DocumentoApiTest {

    private static final RequestPostProcessor MARIA = sesion(3, "ASISTENTE");
    private static final RequestPostProcessor ADMIN = sesion(1, "ADMIN");
    private static final String PDF = "%PDF-1.4 contenido de prueba";
    private static final String CEDULA = "/documentos/DOCUMENTO_IDENTIDAD";
    private static final String MEDICO = "/documentos/APTITUD_MEDICA_ALTURAS";
    private static final String FICHA = """
            {"fechaNacimiento":"1990-05-10","telefono":"300 000 0000","cargo":"AUXILIAR","nivelEducativo":"TECNICO",
             "leeYEscribe":true,"regimen":"CONTRIBUTIVO","arl":"ARL","eps":"EPS","contactoEmergencia":"CONTACTO",
             "telefonoEmergencia":"3010000000"}""";
    private static final String SALUD = "{\"autoriza\":true,\"versionAutorizacion\":\"2026-12\"}";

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

    @BeforeEach
    void inscribir() throws Exception {
        curso = cursos.findAll().stream().filter(c -> c.getNombre().startsWith("Reentrenamiento")).findFirst()
                .orElseThrow();
        Inscripcion i = new Inscripcion();
        i.setUsuario(usuarios.findById(3L).orElseThrow());
        i.setCursoEvento(curso);
        i.setEstado(EstadoInscripcion.PAGADO);
        ruta = "/api/inscripciones/" + inscripciones.save(i).getId() + "/ficha";
        enviar(ruta, FICHA, MARIA).andExpect(status().isOk());
    }

    private static RequestPostProcessor sesion(long id, String rol) {
        return jwt().jwt(j -> j.subject(String.valueOf(id))).authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    private ResultActions enviar(String destino, String cuerpo, RequestPostProcessor quien) throws Exception {
        return mvc.perform(put(destino).with(quien).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private ResultActions subir(String destino, byte[] contenido, RequestPostProcessor quien) throws Exception {
        return mvc.perform(multipart(ruta + destino)
                .file(new MockMultipartFile("archivo", "x.pdf", "application/pdf", contenido)).with(quien));
    }

    private ResultActions subir(String destino, String contenido, RequestPostProcessor quien) throws Exception {
        return subir(destino, contenido.getBytes(StandardCharsets.UTF_8), quien);
    }

    private long idCedula() {
        em.flush();
        return jdbc.queryForObject("select id_documento from documento_inscripcion "
                + "where requisito = 'DOCUMENTO_IDENTIDAD'", Long.class);
    }

    private ResultActions revisar(long id, String resto) throws Exception {
        return enviar(ruta + CEDULA + "/revision", "{\"idDocumento\":" + id + "," + resto + "}", ADMIN);
    }

    @Test
    void loQueSubeElParticipanteDebeQuedarPorRevisarYDescargarseIgual() throws Exception {
        subir(CEDULA, PDF, MARIA).andExpect(status().isOk())
                .andExpect(jsonPath("$.requisitos[0].documento.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.requisitos[0].documento.tipo").value("PDF"))
                .andExpect(jsonPath("$.requisitos[0].entregado").value(false))
                .andExpect(jsonPath("$.requisitos[1].documento").isEmpty());
        for (RequestPostProcessor quien : new RequestPostProcessor[]{MARIA, ADMIN, sesion(9, "COORDINADOR")}) {
            mvc.perform(get(ruta + CEDULA).with(quien)).andExpect(status().isOk())
                    .andExpect(content().contentType("application/pdf"))
                    .andExpect(header().string("Cache-Control", "no-store"))
                    .andExpect(header().string("Content-Disposition", containsString("documento_identidad.pdf")))
                    .andExpect(content().string(PDF));
        }
    }

    @Test
    void nadieMasDebeVerNiCambiarLosDocumentos() throws Exception {
        subir(CEDULA, PDF, MARIA);
        for (RequestPostProcessor quien : new RequestPostProcessor[]{sesion(2, "INSTRUCTOR"), sesion(4, "ASISTENTE")}) {
            mvc.perform(get(ruta + CEDULA).with(quien)).andExpect(status().isForbidden());
            mvc.perform(delete(ruta + CEDULA).with(quien)).andExpect(status().isForbidden());
            subir(CEDULA, PDF, quien).andExpect(status().isForbidden());
            mvc.perform(get("/api/documentos/pendientes").with(quien)).andExpect(status().isForbidden());
        }
        mvc.perform(get(ruta + CEDULA)).andExpect(status().isUnauthorized());
        enviar(ruta + CEDULA + "/revision", "{\"idDocumento\":1,\"aprobado\":true}", MARIA)
                .andExpect(status().isForbidden());
    }

    @Test
    void laBaseDeDatosNoDebeGuardarElArchivoALaVista() throws Exception {
        subir(CEDULA, PDF, MARIA);
        em.flush();
        byte[] guardado = jdbc.queryForObject("select archivo_cifrado from documento_inscripcion", byte[].class);
        assertFalse(new String(guardado, StandardCharsets.ISO_8859_1).contains("contenido"));
    }

    @Test
    void soloDebeAceptarPdfYFotosSegunSuContenido() throws Exception {
        subir(CEDULA, "<html><script>alert(1)</script>", MARIA).andExpect(status().isBadRequest());
        subir(CEDULA, "", MARIA).andExpect(status().isBadRequest());
        subir(CEDULA, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}, MARIA).andExpect(status().isOk())
                .andExpect(jsonPath("$.requisitos[0].documento.tipo").value("JPG"));
        subir("/documentos/ENTRANTE_Y_VIGIA", PDF, MARIA).andExpect(status().isBadRequest());
        subir("/documentos/OTRO", PDF, MARIA).andExpect(status().isBadRequest());
    }

    @Test
    void aprobarDebeMarcarloComoRecibidoYProtegerlo() throws Exception {
        subir(CEDULA, PDF, MARIA);
        revisar(idCedula(), "\"aprobado\":true").andExpect(status().isOk())
                .andExpect(jsonPath("$.requisitos[0].entregado").value(true))
                .andExpect(jsonPath("$.requisitos[0].documento.estado").value("APROBADO"));
        subir(CEDULA, PDF, MARIA).andExpect(status().isConflict());
        mvc.perform(delete(ruta + CEDULA).with(MARIA)).andExpect(status().isConflict());
        enviar(ruta + "/requisitos", "{\"entregados\":[]}", ADMIN).andExpect(status().isConflict());
        enviar(ruta + "/requisitos", "{\"entregados\":[\"DOCUMENTO_IDENTIDAD\",\"LECTOESCRITURA\"]}", ADMIN)
                .andExpect(status().isOk());
    }

    @Test
    void pedirCorregirDebeExigirElMotivoYPermitirSubirOtro() throws Exception {
        subir(CEDULA, PDF, MARIA);
        long primero = idCedula();
        revisar(primero, "\"aprobado\":true");
        revisar(primero, "\"aprobado\":false,\"motivo\":\" \"").andExpect(status().isBadRequest());
        revisar(primero, "\"aprobado\":false,\"motivo\":\"Foto borrosa\"").andExpect(status().isOk())
                .andExpect(jsonPath("$.requisitos[0].entregado").value(false))
                .andExpect(jsonPath("$.requisitos[0].documento.estado").value("CORREGIR"))
                .andExpect(jsonPath("$.requisitos[0].documento.motivo").value("Foto borrosa"));
        subir(CEDULA, PDF + " nuevo", MARIA).andExpect(status().isOk())
                .andExpect(jsonPath("$.requisitos[0].documento.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.requisitos[0].documento.motivo").isEmpty());
        // Lo que se reviso ya no es lo que hay
        revisar(primero, "\"aprobado\":true").andExpect(status().isConflict());
        mvc.perform(get(ruta + CEDULA).with(MARIA)).andExpect(content().string(PDF + " nuevo"));
    }

    @Test
    void loQueSubeElPersonalDebeQuedarAprobado() throws Exception {
        subir(CEDULA, PDF, ADMIN).andExpect(status().isOk())
                .andExpect(jsonPath("$.requisitos[0].entregado").value(true))
                .andExpect(jsonPath("$.requisitos[0].documento.estado").value("APROBADO"));
    }

    @Test
    void elCertificadoMedicoDebeExigirLaAutorizacionYBorrarseAlRetirarla() throws Exception {
        subir(MEDICO, PDF, MARIA).andExpect(status().isConflict());
        enviar(ruta + "/salud", SALUD, MARIA).andExpect(status().isOk());
        subir(MEDICO, PDF, MARIA).andExpect(status().isOk())
                .andExpect(jsonPath("$.requisitos[2].salud").value(true));
        subir(CEDULA, PDF, MARIA).andExpect(status().isOk());
        mvc.perform(delete(ruta + "/salud").with(MARIA)).andExpect(status().isNoContent());
        em.flush();
        em.clear();
        mvc.perform(get(ruta + MEDICO).with(ADMIN)).andExpect(status().isNotFound());
        mvc.perform(get(ruta + CEDULA).with(ADMIN)).andExpect(status().isOk());
    }

    @Test
    void elParticipanteDebePoderBorrarLoQueNoSeHaAprobado() throws Exception {
        subir(CEDULA, PDF, MARIA);
        mvc.perform(delete(ruta + CEDULA).with(MARIA)).andExpect(status().isOk())
                .andExpect(jsonPath("$.requisitos[0].documento").isEmpty());
        mvc.perform(get(ruta + CEDULA).with(MARIA)).andExpect(status().isNotFound());
    }

    @Test
    void losPendientesDebenAgruparsePorInscripcionYNoIncluirCanceladas() throws Exception {
        subir(CEDULA, PDF, MARIA);
        subir("/documentos/LECTOESCRITURA", PDF, MARIA);
        mvc.perform(get("/api/documentos/pendientes").with(ADMIN)).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elementos[0].pendientes").value(2))
                .andExpect(jsonPath("$.elementos[0].inscripcion.nombreUsuario").value("Maria Perez"));
        mvc.perform(patch(ruta.replace("/ficha", "/cancelar")).with(MARIA)).andExpect(status().isOk());
        mvc.perform(get("/api/documentos/pendientes").with(ADMIN)).andExpect(jsonPath("$.total").value(0));
        // Cancelada: no se suben mas, pero puede borrar lo suyo
        subir(CEDULA, PDF, MARIA).andExpect(status().isConflict());
        mvc.perform(delete(ruta + CEDULA).with(MARIA)).andExpect(status().isOk());
    }

    @Test
    void eliminarElCursoDebeBorrarLosDocumentos() throws Exception {
        subir(CEDULA, PDF, MARIA);
        em.flush();
        em.clear();
        mvc.perform(delete("/api/cursos/" + curso.getId()).with(ADMIN)).andExpect(status().isNoContent());
        em.flush();
        assertEquals(0, jdbc.queryForObject("select count(*) from documento_inscripcion", Integer.class));
    }
}

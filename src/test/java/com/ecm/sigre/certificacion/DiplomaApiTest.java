package com.ecm.sigre.certificacion;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecm.sigre.registro.model.Empresa;
import com.ecm.sigre.registro.repository.EmpresaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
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

/** Diploma de Maria (3) en el curso finalizado (4), que aprobo con la inscripcion 3. */
@SpringBootTest(properties = "sigre.diploma.nit=000.000.000-0")
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class DiplomaApiTest {

    private static final String DIPLOMA = "/api/inscripciones/3/diploma";
    private static final RequestPostProcessor MARIA = sesion(3, "ASISTENTE");
    private static final RequestPostProcessor ADMIN = sesion(1, "ADMIN");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EmpresaRepository empresas;

    @Autowired
    private EntityManager base;

    private static RequestPostProcessor sesion(long id, String rol) {
        return jwt().jwt(j -> j.subject(String.valueOf(id))).authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    private ResultActions pedir(RequestPostProcessor quien) throws Exception {
        return mvc.perform(get(DIPLOMA).with(quien));
    }

    private ResultActions elegir(String diseno, RequestPostProcessor quien) throws Exception {
        return mvc.perform(patch("/api/cursos/4/diploma").contentType(MediaType.APPLICATION_JSON)
                .content("{\"disenoDiploma\":" + diseno + "}").with(quien));
    }

    @Test
    void debeTraerLosDatosQueSeImprimen() throws Exception {
        pedir(MARIA).andExpect(status().isOk())
                .andExpect(jsonPath("$.diseno").value("ECM"))
                .andExpect(jsonPath("$.nombreParticipante").value("Maria Perez"))
                .andExpect(jsonPath("$.numeroDocumento").value("1000000003"))
                .andExpect(jsonPath("$.duracionHoras").value(80))
                .andExpect(jsonPath("$.resolucion").value("Resoluci\u00f3n 4272 de 2021"))
                .andExpect(jsonPath("$.arl").value("ARL SURA"))
                .andExpect(jsonPath("$.entrenador").value("Carlos Ortega"))
                .andExpect(jsonPath("$.empresa").isEmpty())
                .andExpect(jsonPath("$.institucion.nit").value("000.000.000-0"))
                .andExpect(jsonPath("$.institucion.licencia").isEmpty());
    }

    @Test
    void debeCompletarLaEmpresaDeLaFichaConSusDatosLegales() throws Exception {
        Empresa empresa = new Empresa("EMPRESAFICTICIA", "EMPRESA FICTICIA");
        empresa.actualizar("EMPRESA FICTICIA", "111.111.111-1", "REPRESENTANTE FICTICIO");
        empresas.save(empresa);
        mvc.perform(put("/api/inscripciones/3/ficha").contentType(MediaType.APPLICATION_JSON).content("""
                        {"fechaNacimiento":"1990-05-10","telefono":"300 000 0000","cargo":"AUXILIAR",
                         "empresa":"Empresa ficticia","nivelEducativo":"TECNICO","leeYEscribe":true,
                         "regimen":"CONTRIBUTIVO","arl":"ARL FICTICIA","eps":"EPS FICTICIA",
                         "contactoEmergencia":"CONTACTO FICTICIO","telefonoEmergencia":"3010000000"}""").with(MARIA))
                .andExpect(status().isOk());
        pedir(MARIA).andExpect(jsonPath("$.nitEmpresa").value("111.111.111-1"))
                .andExpect(jsonPath("$.representanteEmpresa").value("REPRESENTANTE FICTICIO"))
                .andExpect(jsonPath("$.arl").value("ARL FICTICIA"));
    }

    @Test
    void soloDebenVerloElTitularSuInstructorYLaAdministracion() throws Exception {
        pedir(sesion(2, "INSTRUCTOR")).andExpect(status().isOk());
        pedir(ADMIN).andExpect(status().isOk());
        pedir(sesion(4, "ASISTENTE")).andExpect(status().isForbidden());
        pedir(sesion(9, "INSTRUCTOR")).andExpect(status().isForbidden());
        mvc.perform(get(DIPLOMA)).andExpect(status().isUnauthorized());
    }

    @Test
    void laAdministracionDebeElegirElDisenoAunqueElCursoHayaTerminado() throws Exception {
        elegir("\"AZUL\"", ADMIN).andExpect(status().isOk()).andExpect(jsonPath("$.disenoDiploma").value("AZUL"));
        pedir(MARIA).andExpect(jsonPath("$.diseno").value("AZUL"));
        elegir("null", ADMIN).andExpect(status().isBadRequest());
        elegir("\"ECM\"", sesion(2, "INSTRUCTOR")).andExpect(status().isForbidden());
    }

    @Test
    void sinCertificadoOConDatosAlteradosNoDebeHaberDiploma() throws Exception {
        mvc.perform(get("/api/inscripciones/1/diploma").with(MARIA)).andExpect(status().isNotFound());
        base.createNativeQuery("update certificado set nota_definitiva = 10 where id_inscripcion = 3").executeUpdate();
        base.clear();
        pedir(MARIA).andExpect(status().isConflict());
    }
}

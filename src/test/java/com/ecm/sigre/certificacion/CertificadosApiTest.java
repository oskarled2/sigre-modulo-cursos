package com.ecm.sigre.certificacion;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/** Listado de certificados. Los datos de ejemplo traen uno: el de Maria (3), con el instructor de la cuenta 2. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class CertificadosApiTest {

    private static final RequestPostProcessor ADMIN = sesion(1, "ADMIN");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EntityManager base;

    private static RequestPostProcessor sesion(long id, String rol) {
        return jwt().jwt(j -> j.subject(String.valueOf(id))).authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    private ResultActions buscar(RequestPostProcessor quien, String... parametros) throws Exception {
        var peticion = get("/api/certificados").with(quien);
        for (int i = 0; i < parametros.length; i += 2) {
            peticion.param(parametros[i], parametros[i + 1]);
        }
        return mvc.perform(peticion);
    }

    private void debeEncontrar(int total, String... parametros) throws Exception {
        buscar(ADMIN, parametros).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(total));
    }

    private void cambiar(String campo) {
        base.createNativeQuery("update certificado set " + campo + " where id_inscripcion = 3").executeUpdate();
        base.clear();
    }

    @Test
    void debeListarLosCertificadosEmitidos() throws Exception {
        buscar(ADMIN).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elementos[0].numero").value("CERT-TSA-2026-000892"))
                .andExpect(jsonPath("$.elementos[0].idInscripcion").value(3))
                .andExpect(jsonPath("$.elementos[0].nombreUsuario").value("Maria Perez"))
                .andExpect(jsonPath("$.elementos[0].nombreInstructor").value("Carlos Ortega"))
                .andExpect(jsonPath("$.elementos[0].integro").value(true));
    }

    @Test
    void debeBuscarPorTitularCursoNumeroODocumento() throws Exception {
        debeEncontrar(1, "buscar", " maria PEREZ ");
        debeEncontrar(1, "buscar", "coordinador");
        debeEncontrar(1, "buscar", "tsa-2026-000892");
        debeEncontrar(1, "buscar", "1.000.000.003");
        debeEncontrar(0, "buscar", "juan");
        debeEncontrar(0, "buscar", "?");
        debeEncontrar(1, "pagina", "-1", "tamano", "0");
    }

    @Test
    void debeSepararVigentesYVencidos() throws Exception {
        cambiar("fecha_vencimiento = '2099-01-01'");
        debeEncontrar(1, "vigente", "true");
        debeEncontrar(0, "vigente", "false");
        cambiar("fecha_vencimiento = '2020-01-01'");
        debeEncontrar(0, "vigente", "true");
        debeEncontrar(1, "vigente", "false");
    }

    @Test
    void debeAvisarSiUnCertificadoFueAlterado() throws Exception {
        cambiar("nota_definitiva = 10");
        buscar(ADMIN).andExpect(jsonPath("$.elementos[0].integro").value(false));
    }

    @Test
    void elInstructorSoloDebeVerLosDeSusCursosYElParticipanteNinguno() throws Exception {
        buscar(sesion(2, "INSTRUCTOR")).andExpect(jsonPath("$.total").value(1));
        buscar(sesion(9, "INSTRUCTOR")).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
        buscar(sesion(3, "ASISTENTE")).andExpect(status().isForbidden());
        mvc.perform(get("/api/certificados")).andExpect(status().isUnauthorized());
    }
}

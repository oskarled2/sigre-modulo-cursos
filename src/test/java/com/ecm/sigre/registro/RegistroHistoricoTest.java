package com.ecm.sigre.registro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecm.sigre.registro.repository.EmpresaRepository;
import com.ecm.sigre.registro.repository.ParticipanteRepository;
import com.ecm.sigre.registro.repository.RegistroCertificacionRepository;
import com.ecm.sigre.registro.service.ImportadorHistorial;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/** Importacion y consulta del historial con personas ficticias. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class RegistroHistoricoTest {

    private static final String ARCHIVO = "src/test/resources/historial_ficticio.txt";

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private MockMvc mvc;
    @Autowired
    private RegistroCertificacionRepository registros;
    @Autowired
    private ParticipanteRepository participantes;
    @Autowired
    private EmpresaRepository empresas;

    private void importar() throws Exception {
        new ImportadorHistorial(jdbc, ARCHIVO).run(null);
    }

    private RequestPostProcessor admin() {
        return jwt().jwt(j -> j.subject("1")).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private Long idPorNumero(String numero) {
        return jdbc.queryForObject("select id_registro from registro_certificacion where numero_registro = ?",
                Long.class, numero);
    }

    private String consulta(String numero, String documento) {
        return "{\"numeroRegistro\":\"" + numero + "\",\"numeroDocumento\":\"" + documento + "\"}";
    }

    @Test
    void importarDosVecesNoDebeDuplicar() throws Exception {
        importar();
        importar();
        assertEquals(4, registros.count());
        assertEquals(2, participantes.count());
        assertEquals(1, empresas.count());
    }

    @Test
    void laConsultaPublicaDebeExigirNumeroYDocumento() throws Exception {
        importar();
        // El diploma imprime ECM090001 y el Excel guarda ECM90001: es el mismo registro
        mvc.perform(post("/api/certificaciones/verificacion").contentType(MediaType.APPLICATION_JSON)
                        .content(consulta("ECM090001", "1.000.000.901")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreParticipante").value("PERSONA FICTICIA UNO"))
                .andExpect(jsonPath("$.fechaVencimiento").value("2021-07-10"))
                .andExpect(jsonPath("$.vigente").value(false));
        mvc.perform(post("/api/certificaciones/verificacion").contentType(MediaType.APPLICATION_JSON)
                        .content(consulta("ECM90001", "1000000902")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/certificaciones/verificacion").contentType(MediaType.APPLICATION_JSON)
                        .content(consulta("ECM90001", "")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/certificaciones/verificacion").contentType(MediaType.APPLICATION_JSON)
                        .content(consulta("ECM90001", "9".repeat(31))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unaFilaDudosaNoDebeSalirComoVigenteHastaRevisarla() throws Exception {
        importar();
        mvc.perform(post("/api/certificaciones/verificacion").contentType(MediaType.APPLICATION_JSON)
                        .content(consulta("ECM90002", "1000000902")))
                .andExpect(jsonPath("$.estado").value("POR_REVISAR"))
                .andExpect(jsonPath("$.vigente").doesNotExist());
        mvc.perform(patch("/api/certificaciones/" + idPorNumero("ECM90002") + "/estado").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"VALIDA\",\"observacion\":\"Confirmada con la lista de asistencia\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("VALIDA"));
    }

    @Test
    void unRegistroAnuladoSinPersonaNoDebePoderValidarse() throws Exception {
        importar();
        mvc.perform(patch("/api/certificaciones/" + idPorNumero("ECM90003") + "/estado").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"VALIDA\",\"observacion\":\"x\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void elDiplomaDebeTraerLosDatosDeLaEmpresa() throws Exception {
        importar();
        Long idEmpresa = empresas.findAll().get(0).getId();
        mvc.perform(put("/api/empresas/" + idEmpresa).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"EMPRESA FICTICIA S.A.S\",\"nit\":\"900000001-1\","
                                + "\"representanteLegal\":\"REPRESENTANTE FICTICIO\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/certificaciones").param("numero", "ECM90001").with(admin()))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elementos[0].nit").value("900000001-1"))
                .andExpect(jsonPath("$.elementos[0].duracionHoras").value(8))
                .andExpect(jsonPath("$.elementos[0].arl").value("SURA"));
        mvc.perform(put("/api/empresas/" + idEmpresa).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"X\",\"nit\":\"abc\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void siElNumeroExisteEnLosDosProgramasDebePedirElPrograma() throws Exception {
        importar();
        jdbc.update("update registro_certificacion set consecutivo = 90001 where numero_registro = 'ECM9001'");
        String cuerpo = consulta("ECM90001", "1000000901");
        mvc.perform(post("/api/certificaciones/verificacion").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/certificaciones/verificacion").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo.replace("}", ",\"programa\":\"CONFINADOS\"}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroRegistro").value("ECM9001"));
    }
}

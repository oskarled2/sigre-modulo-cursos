package com.ecm.sigre.config;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ecm.sigre.usuarios.model.Usuario;
import com.ecm.sigre.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

/** El primer administrador se crea aunque la clave tenga apostrofo. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:sigre_admin;MODE=MySQL",
        "sigre.datos-demo=false",
        "sigre.jwt.secreto=secreto-ficticio-solo-para-pruebas-1234",
        "sigre.salud.llave=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "sigre.admin.correo=primero@correo.com",
        "sigre.admin.clave=Clave'Ficticia'2026"})
@ActiveProfiles("dev")
class CargaAdministradorInicialTest {

    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private PasswordEncoder claves;

    @Test
    void debeAceptarUnaClaveConApostrofo() {
        Usuario admin = usuarios.findByCorreoIgnoreCase("primero@correo.com").orElseThrow();
        assertTrue(claves.matches("Clave'Ficticia'2026", admin.getPasswordHash()));
    }
}

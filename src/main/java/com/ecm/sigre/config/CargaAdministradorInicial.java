package com.ecm.sigre.config;

import com.ecm.sigre.usuarios.model.TipoDocumento;
import com.ecm.sigre.usuarios.model.Usuario;
import com.ecm.sigre.usuarios.repository.RolRepository;
import com.ecm.sigre.usuarios.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Crea el primer administrador con SIGRE_ADMIN_CORREO y SIGRE_ADMIN_CLAVE si aun no hay usuarios. */
@Component
@Order(2)
@ConditionalOnExpression("!'${sigre.admin.clave:}'.isEmpty()")
public class CargaAdministradorInicial implements ApplicationRunner {

    private static final int CLAVE_MINIMA = 12;

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final PasswordEncoder claves;
    private final String documento;
    private final String correo;
    private final String clave;

    public CargaAdministradorInicial(UsuarioRepository usuarios, RolRepository roles, PasswordEncoder claves,
                                     @Value("${sigre.admin.documento:0}") String documento,
                                     @Value("${sigre.admin.correo}") String correo,
                                     @Value("${sigre.admin.clave}") String clave) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.claves = claves;
        this.documento = documento;
        this.correo = correo;
        this.clave = clave;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (usuarios.count() > 0) {
            return;
        }
        if (correo.isBlank() || clave.length() < CLAVE_MINIMA) {
            throw new IllegalStateException(
                    "Define SIGRE_ADMIN_CORREO y una SIGRE_ADMIN_CLAVE de al menos 12 caracteres");
        }
        usuarios.save(new Usuario(TipoDocumento.CC, documento, "Administrador", "SIGRE", correo.trim(),
                claves.encode(clave), roles.findByNombre("ADMIN").orElseThrow()));
    }
}

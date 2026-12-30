package com.ecm.sigre.seguridad;

import com.ecm.sigre.common.exception.ReglaNegocioException;
import com.ecm.sigre.usuarios.model.Instructor;
import com.ecm.sigre.usuarios.model.Usuario;
import com.ecm.sigre.usuarios.repository.InstructorRepository;
import com.ecm.sigre.usuarios.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

/** Inicio de sesion con correo y clave. */
@Service
public class AutenticacionService {

    private static final Duration DURACION = Duration.ofHours(8);

    private final UsuarioRepository usuarios;
    private final InstructorRepository instructores;
    private final PasswordEncoder claves;
    private final JwtEncoder jwt;
    private final ControlIntentos intentos;
    private final Clock reloj;
    private final String hashFicticio;

    public AutenticacionService(UsuarioRepository usuarios, InstructorRepository instructores,
                                PasswordEncoder claves, JwtEncoder jwt, ControlIntentos intentos, Clock reloj) {
        this.usuarios = usuarios;
        this.instructores = instructores;
        this.claves = claves;
        this.jwt = jwt;
        this.intentos = intentos;
        this.reloj = reloj;
        this.hashFicticio = claves.encode("sin-cuenta");
    }

    /** Valida las credenciales y entrega un token de 8 horas. */
    @Transactional(readOnly = true)
    public SesionResponse iniciar(String correo, String clave) {
        String llave = correo.trim().toLowerCase(Locale.ROOT);
        if (!intentos.intentar(llave)) {
            throw new ReglaNegocioException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos fallidos. Espera 15 minutos");
        }
        Optional<Usuario> cuenta = usuarios.findByCorreoIgnoreCase(llave);
        // Se compara siempre un hash para que el tiempo de respuesta no revele si el correo existe
        boolean claveCorrecta = claves.matches(clave, cuenta.map(Usuario::getPasswordHash).orElse(hashFicticio));
        if (cuenta.isEmpty() || !claveCorrecta || !cuenta.get().isActivo()) {
            throw new ReglaNegocioException(HttpStatus.UNAUTHORIZED, "Correo o clave incorrectos");
        }
        intentos.limpiar(llave);
        Usuario u = cuenta.get();
        Instant ahora = reloj.instant();
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .subject(u.getId().toString())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(DURACION))
                .claim("rol", u.getRol().getNombre())
                .build();
        String token = jwt.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), datos)).getTokenValue();
        return new SesionResponse(token, ahora.plus(DURACION), u.getId(), u.nombreCompleto(), u.getCorreo(),
                u.getRol().getNombre(),
                instructores.findByUsuarioId(u.getId()).map(Instructor::getId).orElse(null));
    }
}

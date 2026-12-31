package com.ecm.sigre.seguridad;

import com.ecm.sigre.usuarios.repository.UsuarioRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;

/**
 * Convierte el token en la sesion con el rol que la cuenta tiene ahora, no el que tenia al entrar. Asi, desactivar
 * una cuenta, cambiarle el rol o la clave tiene efecto en la siguiente peticion. Con una clave temporal la sesion no
 * recibe el rol: solo sirve para cambiar la clave.
 */
class ConversorSesion implements Converter<Jwt, AbstractAuthenticationToken> {

    /** Dato del token con la version de sesion de la cuenta. */
    static final String VERSION = "ver";

    private final UsuarioRepository usuarios;

    ConversorSesion(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt token) {
        Number version = token.getClaim(VERSION);
        UsuarioRepository.EstadoSesion cuenta = usuarios
                .buscarEstadoSiEstaActivo(Long.valueOf(token.getSubject()))
                .filter(c -> version != null && version.intValue() == c.versionSesion())
                .orElseThrow(() -> new InvalidBearerTokenException("La sesion ya no es valida"));
        return new JwtAuthenticationToken(token, cuenta.debeCambiarClave() ? List.of()
                : List.of(new SimpleGrantedAuthority("ROLE_" + cuenta.rol())));
    }
}

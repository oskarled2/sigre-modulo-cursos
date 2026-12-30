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
 * una cuenta o cambiarle el rol tiene efecto en la siguiente peticion.
 */
class ConversorSesion implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UsuarioRepository usuarios;

    ConversorSesion(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt token) {
        String rol = usuarios.buscarRolSiEstaActivo(Long.valueOf(token.getSubject()))
                .orElseThrow(() -> new InvalidBearerTokenException("La cuenta ya no esta activa"));
        return new JwtAuthenticationToken(token, List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
    }
}

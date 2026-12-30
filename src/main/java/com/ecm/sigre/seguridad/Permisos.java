package com.ecm.sigre.seguridad;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Reglas de acceso que se usan en las anotaciones {@code @PreAuthorize}. */
@Component("permisos")
public class Permisos {

    /** Administrador o coordinador. */
    public boolean esAdministrativo(Authentication sesion) {
        return tieneRol(sesion, Set.of("ROLE_ADMIN", "ROLE_COORDINADOR"));
    }

    /** Instructor. Para saber si el curso es suyo se usa {@link AccesoInstructor}. */
    public boolean esInstructor(Authentication sesion) {
        return tieneRol(sesion, Set.of("ROLE_INSTRUCTOR"));
    }

    /** La sesion pertenece al usuario indicado. */
    public boolean esElMismo(Authentication sesion, Long idUsuario) {
        return idUsuario != null && idUsuario.equals(idUsuario(sesion));
    }

    /** Id del usuario de la sesion, o null si no hay token. */
    public static Long idUsuario(Authentication sesion) {
        return sesion != null && sesion.getPrincipal() instanceof Jwt jwt ? Long.valueOf(jwt.getSubject()) : null;
    }

    private static boolean tieneRol(Authentication sesion, Set<String> roles) {
        return sesion != null && sesion.getAuthorities().stream().anyMatch(a -> roles.contains(a.getAuthority()));
    }
}

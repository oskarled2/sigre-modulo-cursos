package com.ecm.sigre.seguridad;

import com.ecm.sigre.usuarios.repository.UsuarioRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

/** Seguridad de la API: token JWT y permisos por rol. Todo lo que no se declara publico exige sesion. */
@Configuration
@EnableMethodSecurity
public class SeguridadConfig {

    private static final int BYTES_MINIMOS = 32;

    /** Llave de firma. Con datos reales es obligatorio definirla; en desarrollo se genera una por arranque. */
    @Bean
    SecretKey llaveJwt(@Value("${sigre.jwt.secreto:}") String secreto,
                       @Value("${sigre.datos-demo:false}") boolean desarrollo) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (secreto.isBlank() && desarrollo) {
            bytes = new byte[BYTES_MINIMOS];
            new SecureRandom().nextBytes(bytes);
        } else if (bytes.length < BYTES_MINIMOS) {
            throw new IllegalStateException(
                    "Define SIGRE_JWT_SECRETO con un texto aleatorio de al menos 32 caracteres");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder codificadorJwt(SecretKey llave) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(llave));
    }

    @Bean
    JwtDecoder decodificadorJwt(SecretKey llave) {
        return NimbusJwtDecoder.withSecretKey(llave).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    PasswordEncoder codificadorClaves() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, UsuarioRepository usuarios) throws Exception {
        return http
                // La API no usa cookies de sesion: el token va en la cabecera Authorization
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/certificaciones/verificacion")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/certificados/*/verificacion").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/publico/cursos", "/api/publico/autorizacion-datos")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/publico/preinscripciones").permitAll()
                        .requestMatchers("/error").permitAll()
                        // Con una clave temporal la sesion no tiene rol y solo llega hasta aqui
                        .requestMatchers(HttpMethod.POST, "/api/auth/clave").authenticated()
                        .anyRequest().hasAnyRole("ADMIN", "COORDINADOR", "INSTRUCTOR", "ASISTENTE"))
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(new ConversorSesion(usuarios))))
                .build();
    }
}

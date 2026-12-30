package com.ecm.sigre;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import java.util.TimeZone;

/**
 * Clase principal del backend del SIGRE (Sistema de Gestion de Registro para Eventos)
 * de E.C.M. Training Center S.A.S.
 *
 * <p>{@code @SpringBootApplication} activa la configuracion automatica de Spring Boot
 * y el escaneo de componentes del paquete {@code com.ecm.sigre}.</p>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class SigreApplication {

    /** Hora de Colombia, aunque el servidor este en otra zona: de ella dependen los cursos y las declaraciones. */
    private static final String ZONA_HORARIA = "America/Bogota";

    /**
     * Punto de entrada de la aplicacion.
     *
     * @param args argumentos de la linea de comandos
     */
    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone(ZONA_HORARIA));
        SpringApplication.run(SigreApplication.class, args);
    }
}

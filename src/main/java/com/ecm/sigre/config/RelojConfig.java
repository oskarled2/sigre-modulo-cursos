package com.ecm.sigre.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Reloj del sistema en un bean, para poder fijar la fecha en las pruebas.
 */
@Configuration
public class RelojConfig {

    /**
     * Reloj en la hora de Colombia, que fija {@link com.ecm.sigre.SigreApplication}.
     *
     * @return reloj del sistema
     */
    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }
}

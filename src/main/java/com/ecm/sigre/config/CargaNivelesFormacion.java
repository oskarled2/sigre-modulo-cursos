package com.ecm.sigre.config;

import static com.ecm.sigre.registro.model.ProgramaFormacion.ALTURAS;
import static com.ecm.sigre.registro.model.ProgramaFormacion.CONFINADOS;

import com.ecm.sigre.registro.model.NivelFormacion;
import com.ecm.sigre.registro.repository.NivelFormacionRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Crea los niveles de formacion que faltan. Las horas salen de las listas de asistencia de E.C.M. y la vigencia,
 * de su relacion de vencimientos; lo que esos documentos no dicen queda en null.
 */
@Component
@Order(1)
public class CargaNivelesFormacion implements ApplicationRunner {

    private static final String RES_ALTURAS = "Resolución 4272 de 2021";
    private static final String RES_CONFINADOS = "Resolución 0491 de 2020";

    private final NivelFormacionRepository niveles;

    public CargaNivelesFormacion(NivelFormacionRepository niveles) {
        this.niveles = niveles;
    }

    @Override
    public void run(ApplicationArguments args) {
        List.of(
                new NivelFormacion("ALT_REENTRENAMIENTO", ALTURAS, "REENTRENAMIENTO EN TRABAJO EN ALTURAS", 8, 18, RES_ALTURAS),
                new NivelFormacion("ALT_AUTORIZADO", ALTURAS, "TRABAJADOR AUTORIZADO EN ALTURAS", 32, 18, RES_ALTURAS),
                new NivelFormacion("ALT_COORDINADOR", ALTURAS, "COORDINADOR DE TRABAJO EN ALTURAS", 80, null, RES_ALTURAS),
                new NivelFormacion("ALT_ACT_COORDINADOR", ALTURAS, "ACTUALIZACIÓN DE COORDINADOR DE TRABAJO EN ALTURAS", null, null, RES_ALTURAS),
                new NivelFormacion("ALT_JEFE_AREA", ALTURAS, "JEFE DE ÁREA PARA TRABAJO EN ALTURAS", 8, null, RES_ALTURAS),
                new NivelFormacion("ALT_AVANZADO", ALTURAS, "TRABAJO EN ALTURAS NIVEL AVANZADO", null, null, "Resolución 1409 de 2012"),
                new NivelFormacion("ALT_BASICO_OPERATIVO", ALTURAS, "TRABAJO EN ALTURAS NIVEL BÁSICO OPERATIVO", null, null, "Resolución 1409 de 2012"),
                new NivelFormacion("ALT_BASICO_ADMINISTRATIVO", ALTURAS, "TRABAJO EN ALTURAS NIVEL BÁSICO ADMINISTRATIVO", null, null, "Resolución 1409 de 2012"),
                new NivelFormacion("EC_ENTRANTE", CONFINADOS, "TRABAJADOR ENTRANTE PARA ESPACIOS CONFINADOS", null, null, RES_CONFINADOS),
                new NivelFormacion("EC_VIGIA", CONFINADOS, "VIGÍA PARA ESPACIOS CONFINADOS", null, null, RES_CONFINADOS),
                new NivelFormacion("EC_SUPERVISOR", CONFINADOS, "SUPERVISOR PARA ESPACIOS CONFINADOS", null, null, RES_CONFINADOS),
                new NivelFormacion("EC_ADMINISTRADOR", CONFINADOS, "ADMINISTRADOR PARA ESPACIOS CONFINADOS", null, null, RES_CONFINADOS)
        ).forEach(n -> {
            if (niveles.findByCodigo(n.getCodigo()).isEmpty()) {
                niveles.save(n);
            }
        });
    }
}

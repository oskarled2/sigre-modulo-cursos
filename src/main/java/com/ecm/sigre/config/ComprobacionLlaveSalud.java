package com.ecm.sigre.config;

import com.ecm.sigre.ficha.repository.DocumentoInscripcionRepository;
import com.ecm.sigre.ficha.repository.FichaSaludRepository;
import com.ecm.sigre.ficha.service.CifradorSalud;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Impide arrancar con una llave distinta a la que cifro los datos de salud y los documentos guardados. Sin esto, la
 * base quedaria con datos de dos llaves. No aplica con datos de demostracion, donde la llave puede ser temporal.
 */
@Component
@ConditionalOnProperty(name = "sigre.datos-demo", havingValue = "false", matchIfMissing = true)
public class ComprobacionLlaveSalud implements ApplicationRunner {

    private final FichaSaludRepository salud;
    private final DocumentoInscripcionRepository documentos;
    private final CifradorSalud cifrador;

    public ComprobacionLlaveSalud(FichaSaludRepository salud, DocumentoInscripcionRepository documentos,
                                  CifradorSalud cifrador) {
        this.salud = salud;
        this.documentos = documentos;
        this.cifrador = cifrador;
    }

    @Override
    @Transactional(readOnly = true)
    public void run(ApplicationArguments args) {
        salud.findFirstByOrderByIdDesc()
                .ifPresent(s -> cifrador.descifrar(s.getFicha().getId(), s.getDatosCifrados()));
        documentos.findFirstByOrderByIdDesc().ifPresent(d ->
                cifrador.descifrarArchivo(d.getFicha().getId(), d.getRequisito(), d.getArchivoCifrado()));
    }
}

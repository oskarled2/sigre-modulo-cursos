package com.ecm.sigre.ficha.repository;

import com.ecm.sigre.ficha.model.FichaSalud;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Acceso a los datos de salud. */
public interface FichaSaludRepository extends JpaRepository<FichaSalud, Long> {

    Optional<FichaSalud> findByFichaInscripcionId(Long idInscripcion);

    /** Registro mas reciente, para comprobar la llave al arrancar. */
    Optional<FichaSalud> findFirstByOrderByIdDesc();

    boolean existsByFichaInscripcionId(Long idInscripcion);
}

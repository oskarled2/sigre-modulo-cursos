package com.ecm.sigre.ficha.repository;

import com.ecm.sigre.ficha.model.FichaInscripcion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Acceso a las fichas de inscripcion. */
public interface FichaInscripcionRepository extends JpaRepository<FichaInscripcion, Long> {

    Optional<FichaInscripcion> findByInscripcionId(Long idInscripcion);
}

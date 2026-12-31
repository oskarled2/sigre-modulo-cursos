package com.ecm.sigre.registro.repository;

import com.ecm.sigre.registro.model.NivelFormacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Acceso a los niveles de formacion. */
public interface NivelFormacionRepository extends JpaRepository<NivelFormacion, Long> {

    Optional<NivelFormacion> findByCodigo(String codigo);
}

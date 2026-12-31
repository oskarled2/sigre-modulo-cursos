package com.ecm.sigre.usuarios.repository;

import com.ecm.sigre.usuarios.model.Instructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio de instructores.
 */
@Repository
public interface InstructorRepository extends JpaRepository<Instructor, Long> {

    /** Registro de instructor de una cuenta. */
    Optional<Instructor> findByUsuarioId(Long idUsuario);

    List<Instructor> findByUsuarioIdIn(Collection<Long> idsUsuario);

    Optional<Instructor> findByNumeroLicenciaIgnoreCase(String numeroLicencia);
}

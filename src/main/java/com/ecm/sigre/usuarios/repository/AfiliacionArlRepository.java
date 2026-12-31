package com.ecm.sigre.usuarios.repository;

import com.ecm.sigre.usuarios.model.AfiliacionArl;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio de afiliaciones a ARL.
 */
@Repository
public interface AfiliacionArlRepository extends JpaRepository<AfiliacionArl, Long> {

    /**
     * Busca la afiliacion mas reciente de un usuario (la de cobertura que termina mas tarde).
     *
     * @param idUsuario identificador del usuario
     * @return la afiliacion, o vacio si el usuario no tiene ARL registrada
     */
    Optional<AfiliacionArl> findFirstByUsuarioIdOrderByFechaFinCoberturaDesc(Long idUsuario);

    /** Afiliaciones de varias personas, primero la que termina mas tarde. */
    List<AfiliacionArl> findByUsuarioIdInOrderByFechaFinCoberturaDesc(Collection<Long> idsUsuario);
}

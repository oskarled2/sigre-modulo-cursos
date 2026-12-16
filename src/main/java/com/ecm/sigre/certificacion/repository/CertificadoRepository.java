package com.ecm.sigre.certificacion.repository;

import com.ecm.sigre.certificacion.model.Certificado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repositorio de certificados.
 */
@Repository
public interface CertificadoRepository extends JpaRepository<Certificado, Long> {

    /**
     * Busca un certificado por su numero publico.
     *
     * @param numero numero del certificado
     * @return el certificado, o vacio si no existe
     */
    Optional<Certificado> findByNumero(String numero);
}

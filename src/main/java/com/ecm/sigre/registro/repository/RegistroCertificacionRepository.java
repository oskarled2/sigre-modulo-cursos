package com.ecm.sigre.registro.repository;

import com.ecm.sigre.registro.model.EstadoCertificacion;
import com.ecm.sigre.registro.model.ProgramaFormacion;
import com.ecm.sigre.registro.model.RegistroCertificacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** Acceso al registro de certificaciones. */
public interface RegistroCertificacionRepository extends JpaRepository<RegistroCertificacion, Long> {

    @EntityGraph(attributePaths = {"participante", "nivel", "empresa"})
    List<RegistroCertificacion> findByParticipanteIdOrderByFechaFinDesc(Long idParticipante);

    @EntityGraph(attributePaths = {"participante", "nivel", "empresa"})
    List<RegistroCertificacion> findByParticipanteNumeroDocumentoOrderByFechaFinDesc(String numeroDocumento);

    @EntityGraph(attributePaths = {"participante", "nivel", "empresa"})
    List<RegistroCertificacion> findByConsecutivoAndParticipanteNumeroDocumento(Integer consecutivo, String documento);

    @Override
    @EntityGraph(attributePaths = {"participante", "nivel", "empresa"})
    Optional<RegistroCertificacion> findById(Long id);

    /** Listado con filtros opcionales. */
    @EntityGraph(attributePaths = {"participante", "nivel", "empresa"})
    @Query("""
            select r from RegistroCertificacion r
            where (:programa is null or r.programa = :programa)
              and (:estado is null or r.estado = :estado)
              and (:consecutivo is null or r.consecutivo = :consecutivo)
            """)
    Page<RegistroCertificacion> buscar(@Param("programa") ProgramaFormacion programa,
                                       @Param("estado") EstadoCertificacion estado,
                                       @Param("consecutivo") Integer consecutivo, Pageable pagina);
}

package com.ecm.sigre.registro.repository;

import com.ecm.sigre.registro.model.Participante;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Acceso al directorio de personas certificadas. */
public interface ParticipanteRepository extends JpaRepository<Participante, Long> {

    /** Busca por el inicio del documento o por parte del primer nombre o primer apellido. */
    @Query("""
            select p from Participante p
            where p.numeroDocumento like concat(:texto, '%')
               or upper(p.primerNombre) like concat('%', upper(:texto), '%')
               or upper(p.primerApellido) like concat('%', upper(:texto), '%')
            """)
    Page<Participante> buscar(@Param("texto") String texto, Pageable pagina);
}

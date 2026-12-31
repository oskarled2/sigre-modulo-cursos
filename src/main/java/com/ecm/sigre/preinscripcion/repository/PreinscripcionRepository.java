package com.ecm.sigre.preinscripcion.repository;

import com.ecm.sigre.preinscripcion.model.EstadoPreinscripcion;
import com.ecm.sigre.preinscripcion.model.Preinscripcion;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/** Repositorio de preinscripciones. */
public interface PreinscripcionRepository extends JpaRepository<Preinscripcion, Long> {

    boolean existsByCursoIdAndNumeroDocumentoAndEstado(Long idCurso, String numeroDocumento,
                                                       EstadoPreinscripcion estado);

    /** Bloquea la solicitud para que dos personas no la revisen a la vez. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Preinscripcion p where p.id = :id")
    Optional<Preinscripcion> buscarParaRevisar(@Param("id") Long id);

    /** Busca por nombre, curso o comienzo del documento. */
    @Query("""
            select p from Preinscripcion p join fetch p.curso c
            where p.estado = :estado
              and (p.numeroDocumento like concat(:documento, '%')
                   or lower(concat(p.nombre, ' ', p.apellido)) like concat('%', lower(:texto), '%')
                   or lower(c.nombre) like concat('%', lower(:texto), '%'))
            """)
    Page<Preinscripcion> buscar(@Param("estado") EstadoPreinscripcion estado, @Param("texto") String texto,
                                @Param("documento") String documento, Pageable pagina);
}

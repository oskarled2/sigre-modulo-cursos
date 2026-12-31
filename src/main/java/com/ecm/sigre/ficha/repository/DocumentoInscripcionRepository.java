package com.ecm.sigre.ficha.repository;

import com.ecm.sigre.ficha.dto.DocumentoResponse;
import com.ecm.sigre.ficha.model.DocumentoInscripcion;
import com.ecm.sigre.ficha.model.RequisitoInscripcion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Acceso a los documentos cargados. Las listas no traen los archivos, que pueden pesar varios megas. */
public interface DocumentoInscripcionRepository extends JpaRepository<DocumentoInscripcion, Long> {

    /** Documentos por revisar de una inscripcion. */
    interface Pendientes {
        Long getIdInscripcion();

        long getCantidad();

        LocalDateTime getDesde();
    }

    Optional<DocumentoInscripcion> findByFichaInscripcionIdAndRequisito(Long idInscripcion,
                                                                        RequisitoInscripcion requisito);

    /** Registro mas reciente, para comprobar la llave al arrancar. */
    Optional<DocumentoInscripcion> findFirstByOrderByIdDesc();

    @Query("""
            select new com.ecm.sigre.ficha.dto.DocumentoResponse(d.id, d.requisito, d.tipo, d.tamano, d.fechaCarga,
                d.estado, d.motivo)
            from DocumentoInscripcion d where d.ficha.id = :idFicha
            """)
    List<DocumentoResponse> listar(@Param("idFicha") Long idFicha);

    /** Borra sin leer los archivos. */
    @Modifying(flushAutomatically = true)
    @Query("delete from DocumentoInscripcion d where d.ficha.id = :idFicha and d.requisito in :requisitos")
    void borrar(@Param("idFicha") Long idFicha, @Param("requisitos") Collection<RequisitoInscripcion> requisitos);

    /** Inscripciones activas con documentos por revisar, primero las que llevan mas tiempo esperando. */
    @Query(value = """
            select i.id as idInscripcion, count(d.id) as cantidad, min(d.fechaCarga) as desde
            from DocumentoInscripcion d join d.ficha f join f.inscripcion i
            where d.estado = com.ecm.sigre.ficha.model.EstadoDocumento.PENDIENTE
              and i.estado <> com.ecm.sigre.cursos.model.EstadoInscripcion.CANCELADO
            group by i.id order by min(d.fechaCarga), i.id
            """, countQuery = """
            select count(distinct i.id) from DocumentoInscripcion d join d.ficha f join f.inscripcion i
            where d.estado = com.ecm.sigre.ficha.model.EstadoDocumento.PENDIENTE
              and i.estado <> com.ecm.sigre.cursos.model.EstadoInscripcion.CANCELADO
            """)
    Page<Pendientes> pendientes(Pageable pagina);
}

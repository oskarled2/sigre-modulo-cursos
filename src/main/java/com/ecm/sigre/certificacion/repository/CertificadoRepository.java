package com.ecm.sigre.certificacion.repository;

import com.ecm.sigre.certificacion.model.Certificado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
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

    /**
     * Certificados por titular, curso, numero o comienzo del documento. {@code instructor} es la cuenta del
     * instructor a cargo; sin el se buscan en todos los cursos.
     */
    @EntityGraph(attributePaths = "inscripcion.cursoEvento.instructor.usuario")
    @Query("""
            select c from Certificado c
            where (:instructor is null or c.inscripcion.cursoEvento.instructor.usuario.id = :instructor)
              and (:vigente is null or (:vigente = true and c.fechaVencimiento >= :hoy)
                   or (:vigente = false and c.fechaVencimiento < :hoy))
              and (lower(c.nombreUsuario) like concat('%', lower(:texto), '%')
                   or lower(c.nombreCurso) like concat('%', lower(:texto), '%')
                   or lower(c.numero) like concat('%', lower(:texto), '%')
                   or c.inscripcion.usuario.numeroDocumento like concat(:documento, '%'))
            """)
    Page<Certificado> buscar(@Param("texto") String texto, @Param("documento") String documento,
                             @Param("vigente") Boolean vigente, @Param("hoy") LocalDate hoy,
                             @Param("instructor") Long instructor, Pageable pagina);
}

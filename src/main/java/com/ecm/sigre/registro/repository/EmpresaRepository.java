package com.ecm.sigre.registro.repository;

import com.ecm.sigre.registro.model.Empresa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Acceso a las empresas. */
public interface EmpresaRepository extends JpaRepository<Empresa, Long> {

    Page<Empresa> findByNombreContainingIgnoreCase(String nombre, Pageable pagina);

    Optional<Empresa> findFirstByNombreIgnoreCaseOrderById(String nombre);

    boolean existsByNitAndIdNot(String nit, Long id);
}

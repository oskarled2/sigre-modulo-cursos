package com.ecm.sigre.registro.repository;

import com.ecm.sigre.registro.model.Empresa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a las empresas. */
public interface EmpresaRepository extends JpaRepository<Empresa, Long> {

    Page<Empresa> findByNombreContainingIgnoreCase(String nombre, Pageable pagina);

    boolean existsByNitAndIdNot(String nit, Long id);
}

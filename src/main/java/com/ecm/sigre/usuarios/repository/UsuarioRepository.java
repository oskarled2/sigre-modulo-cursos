package com.ecm.sigre.usuarios.repository;

import com.ecm.sigre.usuarios.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repositorio de usuarios.
 */
@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /** Cuenta por correo, sin distinguir mayusculas. */
    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    /** Nombre del rol actual de una cuenta activa; vacio si no existe o esta inhabilitada. */
    @Query("select u.rol.nombre from Usuario u where u.id = :id and u.activo = true")
    Optional<String> buscarRolSiEstaActivo(@Param("id") Long id);
}

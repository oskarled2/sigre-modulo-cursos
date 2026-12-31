package com.ecm.sigre.usuarios.repository;

import com.ecm.sigre.usuarios.model.Usuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio de usuarios.
 */
@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /** Cuenta por correo, sin distinguir mayusculas. */
    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    Optional<Usuario> findByNumeroDocumento(String numeroDocumento);

    List<Usuario> findByNumeroDocumentoIn(Collection<String> numerosDocumento);

    /** Cuenta que se va a cambiar. Bloquea su fila para que dos cambios simultaneos se hagan uno a uno. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.id = :id")
    Optional<Usuario> buscarParaCambiar(@Param("id") Long id);

    /** Lo que hace falta para aceptar un token de la cuenta. */
    record EstadoSesion(String rol, int versionSesion, boolean debeCambiarClave) {
    }

    /** Estado actual de una cuenta activa; vacio si no existe o esta inhabilitada. */
    @Query("""
            select new com.ecm.sigre.usuarios.repository.UsuarioRepository$EstadoSesion(
                u.rol.nombre, u.versionSesion, u.debeCambiarClave)
            from Usuario u where u.id = :id and u.activo = true
            """)
    Optional<EstadoSesion> buscarEstadoSiEstaActivo(@Param("id") Long id);

    /** Cuentas de un rol por nombre, correo o comienzo del documento. */
    @Query("""
            select u from Usuario u join fetch u.rol r
            where r.nombre = :rol and (:activo is null or u.activo = :activo)
              and (u.numeroDocumento like concat(:documento, '%')
                   or lower(concat(u.nombre, ' ', u.apellido)) like concat('%', lower(:texto), '%')
                   or lower(u.correo) like concat('%', lower(:texto), '%'))
            """)
    Page<Usuario> buscarCuentas(@Param("rol") String rol, @Param("texto") String texto,
                                @Param("documento") String documento, @Param("activo") Boolean activo,
                                Pageable pagina);
}

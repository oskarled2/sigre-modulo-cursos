package com.ecm.sigre.ficha.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/** Datos sensibles de salud (Ley 1581 de 2012). Solo existe si el participante autorizo su uso. */
@Entity
@Table(name = "ficha_salud")
public class FichaSalud {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ficha_salud")
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_ficha", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private FichaInscripcion ficha;

    /** {@link DatosSalud} cifrados por CifradorSalud. */
    @Column(name = "datos_cifrados", nullable = false, columnDefinition = "text")
    private String datosCifrados;

    @Enumerated(EnumType.STRING)
    @Column(name = "medio_autorizacion", nullable = false, columnDefinition = "varchar(20)")
    private MedioAutorizacion medioAutorizacion;

    /** Version del texto que el participante acepto. */
    @Column(name = "version_autorizacion", nullable = false, length = 20)
    private String versionAutorizacion;

    /** Momento en que acepto en la aplicacion, o dia en que firmo el formato en papel. */
    @Column(name = "fecha_autorizacion", nullable = false)
    private LocalDateTime fechaAutorizacion;

    /** Momento en que la autorizacion se registro en el sistema. */
    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;

    /** Usuario que registro la autorizacion. */
    @Column(name = "id_usuario_registro", nullable = false)
    private Long idUsuarioRegistro;

    /** Constructor requerido por JPA. */
    protected FichaSalud() {
    }

    public FichaSalud(FichaInscripcion ficha) {
        this.ficha = ficha;
    }

    /** Reemplaza los datos sin cambiar la autorizacion. */
    public void actualizar(String datosCifrados) {
        this.datosCifrados = datosCifrados;
    }

    /** Deja constancia de la autorizacion: cuando autorizo el participante y quien y cuando la registro. */
    public void autorizar(MedioAutorizacion medio, String version, LocalDateTime autorizacion, Long idUsuario,
                          LocalDateTime registro) {
        this.medioAutorizacion = medio;
        this.versionAutorizacion = version;
        this.fechaAutorizacion = autorizacion;
        this.idUsuarioRegistro = idUsuario;
        this.fechaRegistro = registro;
    }

    public Long getId() {
        return id;
    }

    public FichaInscripcion getFicha() {
        return ficha;
    }

    public String getDatosCifrados() {
        return datosCifrados;
    }

    public MedioAutorizacion getMedioAutorizacion() {
        return medioAutorizacion;
    }

    public String getVersionAutorizacion() {
        return versionAutorizacion;
    }

    public LocalDateTime getFechaAutorizacion() {
        return fechaAutorizacion;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public Long getIdUsuarioRegistro() {
        return idUsuarioRegistro;
    }
}

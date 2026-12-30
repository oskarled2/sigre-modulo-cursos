package com.ecm.sigre.ficha.model;

import com.ecm.sigre.ficha.dto.SaludRequest;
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

    @Column(name = "grupo_sanguineo", length = 2)
    private String grupoSanguineo;

    @Column(name = "factor_rh", length = 1)
    private String factorRh;

    @Column(name = "tiene_alergias")
    private Boolean tieneAlergias;

    @Column(name = "alergias", length = 300)
    private String alergias;

    @Column(name = "toma_medicamentos")
    private Boolean tomaMedicamentos;

    @Column(name = "medicamentos", length = 300)
    private String medicamentos;

    @Column(name = "lesiones_recientes", length = 300)
    private String lesionesRecientes;

    @Column(name = "enfermedades_actuales", length = 300)
    private String enfermedadesActuales;

    @Column(name = "examen_medico_apto")
    private Boolean examenMedicoApto;

    @Column(name = "consumio_alcohol_24h")
    private Boolean consumioAlcohol24h;

    @Column(name = "consumio_sustancias_24h")
    private Boolean consumioSustancias24h;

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
    public void actualizar(SaludRequest d) {
        this.grupoSanguineo = d.grupoSanguineo();
        this.factorRh = d.factorRh();
        this.tieneAlergias = d.tieneAlergias();
        this.alergias = d.alergias();
        this.tomaMedicamentos = d.tomaMedicamentos();
        this.medicamentos = d.medicamentos();
        this.lesionesRecientes = d.lesionesRecientes();
        this.enfermedadesActuales = d.enfermedadesActuales();
        this.examenMedicoApto = d.examenMedicoApto();
        this.consumioAlcohol24h = d.consumioAlcohol24h();
        this.consumioSustancias24h = d.consumioSustancias24h();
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

    public String getGrupoSanguineo() {
        return grupoSanguineo;
    }

    public String getFactorRh() {
        return factorRh;
    }

    public Boolean getTieneAlergias() {
        return tieneAlergias;
    }

    public String getAlergias() {
        return alergias;
    }

    public Boolean getTomaMedicamentos() {
        return tomaMedicamentos;
    }

    public String getMedicamentos() {
        return medicamentos;
    }

    public String getLesionesRecientes() {
        return lesionesRecientes;
    }

    public String getEnfermedadesActuales() {
        return enfermedadesActuales;
    }

    public Boolean getExamenMedicoApto() {
        return examenMedicoApto;
    }

    public Boolean getConsumioAlcohol24h() {
        return consumioAlcohol24h;
    }

    public Boolean getConsumioSustancias24h() {
        return consumioSustancias24h;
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

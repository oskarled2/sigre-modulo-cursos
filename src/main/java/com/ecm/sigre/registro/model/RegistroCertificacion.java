package com.ecm.sigre.registro.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/** Fila del registro de certificaciones que E.C.M. reporta al Ministerio del Trabajo. */
@Entity
@Table(name = "registro_certificacion",
        indexes = @Index(name = "ix_registro_numero", columnList = "programa, consecutivo"))
public class RegistroCertificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_registro")
    private Long id;

    /** Archivo y fila de origen; impide importar dos veces la misma fila. */
    @Column(name = "clave_origen", nullable = false, unique = true, length = 60)
    private String claveOrigen;

    /** Cada programa lleva su propia numeracion. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20)")
    private ProgramaFormacion programa;

    /** Numero impreso en el diploma, por ejemplo ECM34728. No es unico: el historial trae repetidos. */
    @Column(name = "numero_registro", nullable = false, length = 20)
    private String numeroRegistro;

    /** Parte numerica del registro: ECM034728 y ECM34728 son el mismo. */
    @Column(nullable = false)
    private Integer consecutivo;

    /** Null solo en registros anulados que no conservaron los datos de la persona. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_participante")
    private Participante participante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_nivel")
    private NivelFormacion nivel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_empresa")
    private Empresa empresa;

    @Column(name = "fecha_inicio")
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin")
    private LocalDate fechaFin;

    @Column(length = 150)
    private String empleador;

    @Column(length = 60)
    private String sector;

    @Column(length = 100)
    private String cargo;

    @Column(name = "area_trabajo", length = 60)
    private String areaTrabajo;

    @Column(length = 80)
    private String arl;

    @Column(length = 100)
    private String entrenador;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20)")
    private EstadoCertificacion estado;

    /** Motivo de la revision o de la anulacion. */
    @Column(length = 300)
    private String observacion;

    /** Constructor requerido por JPA. */
    protected RegistroCertificacion() {
    }

    public RegistroCertificacion(String claveOrigen, ProgramaFormacion programa, String numeroRegistro,
                                 Integer consecutivo, Participante participante, NivelFormacion nivel,
                                 Empresa empresa, LocalDate fechaInicio, LocalDate fechaFin,
                                 EstadoCertificacion estado) {
        this.claveOrigen = claveOrigen;
        this.programa = programa;
        this.numeroRegistro = numeroRegistro;
        this.consecutivo = consecutivo;
        this.participante = participante;
        this.nivel = nivel;
        this.empresa = empresa;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.estado = estado;
    }

    /** Fecha de vencimiento, o null si falta la fecha final o la vigencia del nivel. */
    public LocalDate fechaVencimiento() {
        if (fechaFin == null || nivel == null || nivel.getVigenciaMeses() == null) {
            return null;
        }
        return fechaFin.plusMonths(nivel.getVigenciaMeses());
    }

    /** Resuelve una fila dudosa o anula un registro. */
    public void cambiarEstado(EstadoCertificacion estado, String observacion) {
        this.estado = estado;
        this.observacion = observacion;
    }

    public Long getId() {
        return id;
    }

    public String getClaveOrigen() {
        return claveOrigen;
    }

    public ProgramaFormacion getPrograma() {
        return programa;
    }

    public String getNumeroRegistro() {
        return numeroRegistro;
    }

    public Integer getConsecutivo() {
        return consecutivo;
    }

    public Participante getParticipante() {
        return participante;
    }

    public NivelFormacion getNivel() {
        return nivel;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public String getEmpleador() {
        return empleador;
    }

    public String getSector() {
        return sector;
    }

    public String getCargo() {
        return cargo;
    }

    public String getAreaTrabajo() {
        return areaTrabajo;
    }

    public String getArl() {
        return arl;
    }

    public String getEntrenador() {
        return entrenador;
    }

    public EstadoCertificacion getEstado() {
        return estado;
    }

    public String getObservacion() {
        return observacion;
    }
}

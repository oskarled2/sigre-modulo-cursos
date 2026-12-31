package com.ecm.sigre.preinscripcion.model;

import com.ecm.sigre.cursos.model.CursoEvento;
import com.ecm.sigre.usuarios.model.TipoDocumento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/** Solicitud de inscripcion que llega por el enlace publico, sin cuenta. No ocupa cupo hasta que se aprueba. */
@Entity
@Table(name = "preinscripcion", indexes = @Index(name = "ix_preinscripcion_estado", columnList = "estado"))
public class Preinscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_preinscripcion")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_curso", nullable = false,
            foreignKey = @ForeignKey(name = "fk_preinscripcion_curso"))
    @OnDelete(action = OnDeleteAction.CASCADE)
    private CursoEvento curso;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_documento", nullable = false, columnDefinition = "varchar(10)")
    private TipoDocumento tipoDocumento;

    @Column(name = "numero_documento", nullable = false, length = 20)
    private String numeroDocumento;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "apellido", nullable = false, length = 100)
    private String apellido;

    @Column(name = "email", nullable = false, length = 100)
    private String correo;

    @Column(name = "telefono", nullable = false, length = 20)
    private String telefono;

    /** Datos generales de la ficha en JSON. Se borran al revisar: pasan a la ficha o ya no hacen falta. */
    @Column(name = "datos_ficha", length = 4000)
    private String datosFicha;

    @Column(name = "version_autorizacion", nullable = false, length = 20)
    private String versionAutorizacion;

    @Column(name = "fecha_solicitud", nullable = false)
    private LocalDateTime fechaSolicitud;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, columnDefinition = "varchar(20)")
    private EstadoPreinscripcion estado = EstadoPreinscripcion.PENDIENTE;

    @Column(name = "motivo_rechazo", length = 300)
    private String motivoRechazo;

    @Column(name = "fecha_revision")
    private LocalDateTime fechaRevision;

    @Column(name = "id_usuario_revision")
    private Long idUsuarioRevision;

    /** Constructor requerido por JPA. */
    protected Preinscripcion() {
    }

    public Preinscripcion(CursoEvento curso, TipoDocumento tipoDocumento, String numeroDocumento, String nombre,
                          String apellido, String correo, String telefono, String datosFicha,
                          String versionAutorizacion, LocalDateTime fechaSolicitud) {
        this.curso = curso;
        this.tipoDocumento = tipoDocumento;
        this.numeroDocumento = numeroDocumento;
        this.nombre = nombre;
        this.apellido = apellido;
        this.correo = correo;
        this.telefono = telefono;
        this.datosFicha = datosFicha;
        this.versionAutorizacion = versionAutorizacion;
        this.fechaSolicitud = fechaSolicitud;
    }

    public void aprobar(Long idUsuario, LocalDateTime momento) {
        revisar(EstadoPreinscripcion.APROBADA, idUsuario, momento);
    }

    public void rechazar(String motivo, Long idUsuario, LocalDateTime momento) {
        this.motivoRechazo = motivo;
        revisar(EstadoPreinscripcion.RECHAZADA, idUsuario, momento);
    }

    private void revisar(EstadoPreinscripcion resultado, Long idUsuario, LocalDateTime momento) {
        this.estado = resultado;
        this.idUsuarioRevision = idUsuario;
        this.fechaRevision = momento;
        this.datosFicha = null;
    }

    public Long getId() {
        return id;
    }

    public CursoEvento getCurso() {
        return curso;
    }

    public TipoDocumento getTipoDocumento() {
        return tipoDocumento;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public String getNombre() {
        return nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public String getCorreo() {
        return correo;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getDatosFicha() {
        return datosFicha;
    }

    public LocalDateTime getFechaSolicitud() {
        return fechaSolicitud;
    }

    public EstadoPreinscripcion getEstado() {
        return estado;
    }

    public String getMotivoRechazo() {
        return motivoRechazo;
    }

    public LocalDateTime getFechaRevision() {
        return fechaRevision;
    }
}

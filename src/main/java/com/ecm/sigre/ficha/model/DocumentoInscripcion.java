package com.ecm.sigre.ficha.model;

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
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/**
 * Archivo que respalda un requisito de la ficha. Hay uno por requisito: al reemplazarlo se crea otro registro, asi
 * el id identifica exactamente el archivo que se reviso.
 */
@Entity
@DynamicUpdate
@Table(name = "documento_inscripcion",
        uniqueConstraints = @UniqueConstraint(name = "uk_documento_requisito", columnNames = {"id_ficha", "requisito"}),
        indexes = @Index(name = "ix_documento_estado", columnList = "estado"))
public class DocumentoInscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_documento")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_ficha", nullable = false, foreignKey = @ForeignKey(name = "fk_documento_ficha"))
    @OnDelete(action = OnDeleteAction.CASCADE)
    private FichaInscripcion ficha;

    @Enumerated(EnumType.STRING)
    @Column(name = "requisito", nullable = false, columnDefinition = "varchar(40)")
    private RequisitoInscripcion requisito;

    /** Archivo cifrado por CifradorSalud. */
    @Lob
    @Column(name = "archivo_cifrado", nullable = false, columnDefinition = "longblob")
    private byte[] archivoCifrado;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, columnDefinition = "varchar(10)")
    private TipoArchivo tipo;

    @Column(name = "tamano", nullable = false)
    private int tamano;

    @Column(name = "fecha_carga", nullable = false)
    private LocalDateTime fechaCarga;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, columnDefinition = "varchar(20)")
    private EstadoDocumento estado = EstadoDocumento.PENDIENTE;

    /** Que debe corregir el participante. */
    @Column(name = "motivo", length = 300)
    private String motivo;

    @Column(name = "fecha_revision")
    private LocalDateTime fechaRevision;

    @Column(name = "id_usuario_revision")
    private Long idUsuarioRevision;

    /** Constructor requerido por JPA. */
    protected DocumentoInscripcion() {
    }

    public DocumentoInscripcion(FichaInscripcion ficha, RequisitoInscripcion requisito, byte[] archivoCifrado,
                                TipoArchivo tipo, int tamano, LocalDateTime fechaCarga) {
        this.ficha = ficha;
        this.requisito = requisito;
        this.archivoCifrado = archivoCifrado;
        this.tipo = tipo;
        this.tamano = tamano;
        this.fechaCarga = fechaCarga;
    }

    /** Aprueba el documento, o pide corregirlo si hay motivo. */
    public void revisar(String motivoCorreccion, Long idUsuario, LocalDateTime momento) {
        this.estado = motivoCorreccion == null ? EstadoDocumento.APROBADO : EstadoDocumento.CORREGIR;
        this.motivo = motivoCorreccion;
        this.idUsuarioRevision = idUsuario;
        this.fechaRevision = momento;
    }

    public Long getId() {
        return id;
    }

    public FichaInscripcion getFicha() {
        return ficha;
    }

    public RequisitoInscripcion getRequisito() {
        return requisito;
    }

    public byte[] getArchivoCifrado() {
        return archivoCifrado;
    }

    public TipoArchivo getTipo() {
        return tipo;
    }

    public EstadoDocumento getEstado() {
        return estado;
    }
}

package com.ecm.sigre.certificacion.model;

import com.ecm.sigre.cursos.model.Inscripcion;
import com.ecm.sigre.cursos.model.ReglasTsa;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Certificado emitido al aprobar un curso (tabla {@code certificado}).
 *
 * <p>Guarda una copia de los datos certificados y su hash SHA-256: si alguien cambia
 * un dato en la base de datos, el hash deja de coincidir y la verificacion lo detecta.</p>
 */
@Entity
@Table(name = "certificado")
public class Certificado {

    /** Identificador del certificado (PK). */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_certificado")
    private Long id;

    /** Inscripcion aprobada que origina el certificado. */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_inscripcion", nullable = false, unique = true)
    private Inscripcion inscripcion;

    /** Numero consecutivo publico (CERT-TSA-AAAA-000000). */
    @Column(nullable = false, unique = true, length = 30)
    private String numero;

    /** Hash SHA-256 de {@link #contenidoFirmado()}. */
    @Column(name = "hash_sha256", nullable = false, length = 64)
    private String hash;

    @Column(name = "fecha_expedicion", nullable = false)
    private LocalDate fechaExpedicion;

    @Column(name = "fecha_vencimiento", nullable = false)
    private LocalDate fechaVencimiento;

    @Column(name = "id_usuario", nullable = false)
    private Long idUsuario;

    @Column(name = "nombre_usuario", nullable = false, length = 120)
    private String nombreUsuario;

    @Column(name = "nombre_curso", nullable = false, length = 150)
    private String nombreCurso;

    @Column(name = "duracion_horas", nullable = false)
    private Integer duracionHoras;

    @Column(name = "nota_definitiva", nullable = false, precision = 4, scale = 2)
    private BigDecimal notaDefinitiva;

    /** Constructor requerido por JPA. */
    protected Certificado() {
    }

    /**
     * Emite y firma un certificado para una inscripcion aprobada.
     *
     * @param inscripcion     inscripcion aprobada
     * @param numero          numero consecutivo
     * @param fechaExpedicion fecha de expedicion
     */
    public Certificado(Inscripcion inscripcion, String numero, LocalDate fechaExpedicion) {
        this.inscripcion = inscripcion;
        this.numero = numero;
        this.fechaExpedicion = fechaExpedicion;
        this.fechaVencimiento = fechaExpedicion.plusMonths(
                ReglasTsa.vigenciaMeses(inscripcion.getCursoEvento().getNombre()));
        this.idUsuario = inscripcion.getUsuario().getId();
        this.nombreUsuario = inscripcion.getUsuario().nombreCompleto();
        this.nombreCurso = inscripcion.getCursoEvento().getNombre();
        this.duracionHoras = inscripcion.getCursoEvento().getDuracionHoras();
        this.notaDefinitiva = inscripcion.getNotaDefinitiva();
        this.hash = ReglasTsa.sha256(contenidoFirmado());
    }

    /**
     * Texto que firma el hash. Debe coincidir con {@code contenidoFirmado} del frontend.
     *
     * @return datos certificados separados por barras
     */
    public String contenidoFirmado() {
        return String.join("|", numero, String.valueOf(idUsuario), nombreUsuario, nombreCurso,
                String.valueOf(duracionHoras), notaDefinitiva.setScale(2).toPlainString(),
                fechaExpedicion.toString(), fechaVencimiento.toString());
    }

    /**
     * Indica si los datos guardados siguen coincidiendo con el hash.
     *
     * @return {@code true} si el certificado no fue alterado
     */
    public boolean esIntegro() {
        return ReglasTsa.sha256(contenidoFirmado()).equals(hash);
    }

    /**
     * Indica si el certificado sigue vigente en la fecha indicada.
     *
     * @param hoy fecha de referencia
     * @return {@code true} si no ha vencido
     */
    public boolean estaVigente(LocalDate hoy) {
        return !fechaVencimiento.isBefore(hoy);
    }

    public Long getId() {
        return id;
    }

    public Inscripcion getInscripcion() {
        return inscripcion;
    }

    public String getNumero() {
        return numero;
    }

    public String getHash() {
        return hash;
    }

    public LocalDate getFechaExpedicion() {
        return fechaExpedicion;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public Long getIdUsuario() {
        return idUsuario;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getNombreCurso() {
        return nombreCurso;
    }

    public Integer getDuracionHoras() {
        return duracionHoras;
    }

    public BigDecimal getNotaDefinitiva() {
        return notaDefinitiva;
    }

    /**
     * Cambia la nota guardada sin volver a firmar. Solo existe para las pruebas de alteracion.
     *
     * @param notaDefinitiva nota alterada
     */
    void alterarNotaParaPruebas(BigDecimal notaDefinitiva) {
        this.notaDefinitiva = notaDefinitiva;
    }
}

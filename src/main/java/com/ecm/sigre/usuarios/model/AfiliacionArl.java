package com.ecm.sigre.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Afiliacion de un usuario a una ARL (tabla {@code afiliacion_arl}).
 *
 * <p>La Resolucion 4272 de 2021 exige que quien trabaja en alturas este afiliado
 * con nivel de riesgo V durante todo el curso (RF-01).</p>
 */
@Entity
@Table(name = "afiliacion_arl")
public class AfiliacionArl {

    /** Identificador de la afiliacion (PK). */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_afiliacion")
    private Long id;

    /** Usuario afiliado. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    /** Nombre de la administradora (por ejemplo, ARL SURA). */
    @Column(name = "nombre_arl", nullable = false, length = 100)
    private String nombreArl;

    /** Nivel de riesgo cubierto: I, II, III, IV o V. */
    @Column(name = "nivel_riesgo", nullable = false, length = 3)
    private String nivelRiesgo;

    /** Primer dia de cobertura. */
    @Column(name = "fecha_inicio_cobertura", nullable = false)
    private LocalDate fechaInicioCobertura;

    /** Ultimo dia de cobertura. */
    @Column(name = "fecha_fin_cobertura", nullable = false)
    private LocalDate fechaFinCobertura;

    /** Constructor requerido por JPA. */
    protected AfiliacionArl() {
    }

    /**
     * Crea una afiliacion.
     *
     * @param usuario              usuario afiliado
     * @param nombreArl            nombre de la ARL
     * @param nivelRiesgo          nivel de riesgo (I a V)
     * @param fechaInicioCobertura inicio de la cobertura
     * @param fechaFinCobertura    fin de la cobertura
     */
    public AfiliacionArl(Usuario usuario, String nombreArl, String nivelRiesgo,
                         LocalDate fechaInicioCobertura, LocalDate fechaFinCobertura) {
        this.usuario = usuario;
        this.nombreArl = nombreArl;
        this.nivelRiesgo = nivelRiesgo;
        this.fechaInicioCobertura = fechaInicioCobertura;
        this.fechaFinCobertura = fechaFinCobertura;
    }

    /** Corrige los datos de la afiliacion. */
    public void actualizar(String nombreArl, String nivelRiesgo, LocalDate fechaInicioCobertura,
                           LocalDate fechaFinCobertura) {
        this.nombreArl = nombreArl;
        this.nivelRiesgo = nivelRiesgo;
        this.fechaInicioCobertura = fechaInicioCobertura;
        this.fechaFinCobertura = fechaFinCobertura;
    }

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public String getNombreArl() {
        return nombreArl;
    }

    public String getNivelRiesgo() {
        return nivelRiesgo;
    }

    public LocalDate getFechaInicioCobertura() {
        return fechaInicioCobertura;
    }

    public LocalDate getFechaFinCobertura() {
        return fechaFinCobertura;
    }
}

package com.ecm.sigre.registro.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Nivel de formacion (reentrenamiento, autorizado, vigia, etc.) con los datos que van en el diploma. */
@Entity
@Table(name = "nivel_formacion")
public class NivelFormacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_nivel")
    private Long id;

    /** Codigo estable, por ejemplo ALT_REENTRENAMIENTO. */
    @Column(nullable = false, unique = true, length = 40)
    private String codigo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20)")
    private ProgramaFormacion programa;

    /** Nombre del curso tal como se imprime en el diploma. */
    @Column(nullable = false, length = 150)
    private String nombre;

    /** Horas; null mientras E.C.M. no las confirme. */
    @Column(name = "duracion_horas")
    private Integer duracionHoras;

    /** Meses de vigencia; null mientras E.C.M. no los confirme. */
    @Column(name = "vigencia_meses")
    private Integer vigenciaMeses;

    @Column(nullable = false, length = 80)
    private String resolucion;

    /** Constructor requerido por JPA. */
    protected NivelFormacion() {
    }

    public NivelFormacion(String codigo, ProgramaFormacion programa, String nombre, Integer duracionHoras,
                          Integer vigenciaMeses, String resolucion) {
        this.codigo = codigo;
        this.programa = programa;
        this.nombre = nombre;
        this.duracionHoras = duracionHoras;
        this.vigenciaMeses = vigenciaMeses;
        this.resolucion = resolucion;
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public ProgramaFormacion getPrograma() {
        return programa;
    }

    public String getNombre() {
        return nombre;
    }

    public Integer getDuracionHoras() {
        return duracionHoras;
    }

    public Integer getVigenciaMeses() {
        return vigenciaMeses;
    }

    public String getResolucion() {
        return resolucion;
    }
}

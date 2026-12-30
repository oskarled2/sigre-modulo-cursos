package com.ecm.sigre.registro.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Empresa que envia a sus trabajadores a formacion. */
@Entity
@Table(name = "empresa")
public class Empresa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_empresa")
    private Long id;

    /** Nombre sin espacios, tildes ni tipo de sociedad; evita empresas repetidas. */
    @Column(nullable = false, unique = true, length = 150)
    private String clave;

    @Column(nullable = false, length = 200)
    private String nombre;

    @Column(unique = true, length = 20)
    private String nit;

    @Column(name = "representante_legal", length = 150)
    private String representanteLegal;

    /** Constructor requerido por JPA. */
    protected Empresa() {
    }

    public Empresa(String clave, String nombre) {
        this.clave = clave;
        this.nombre = nombre;
    }

    /** Completa los datos legales que el historial de Excel no trae. */
    public void actualizar(String nombre, String nit, String representanteLegal) {
        this.nombre = nombre;
        this.nit = nit;
        this.representanteLegal = representanteLegal;
    }

    public Long getId() {
        return id;
    }

    public String getClave() {
        return clave;
    }

    public String getNombre() {
        return nombre;
    }

    public String getNit() {
        return nit;
    }

    public String getRepresentanteLegal() {
        return representanteLegal;
    }
}

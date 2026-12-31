package com.ecm.sigre.ficha.model;

import com.ecm.sigre.cursos.model.Inscripcion;
import com.ecm.sigre.ficha.dto.FichaRequest;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/** Ficha de inscripcion de E.C.M. (FR06 y FR016). Los datos de salud van aparte, en {@link FichaSalud}. */
@Entity
@Table(name = "ficha_inscripcion")
public class FichaInscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ficha")
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_inscripcion", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Inscripcion inscripcion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;

    @Column(name = "telefono", length = 20)
    private String telefono;

    @Column(name = "empresa", length = 200)
    private String empresa;

    @Column(name = "cargo", length = 100)
    private String cargo;

    @Column(name = "area_trabajo", length = 60)
    private String areaTrabajo;

    @Column(name = "sector", length = 60)
    private String sector;

    @Column(name = "nivel_educativo", length = 60)
    private String nivelEducativo;

    @Column(name = "lee_y_escribe")
    private Boolean leeYEscribe;

    @Enumerated(EnumType.STRING)
    @Column(name = "regimen", columnDefinition = "varchar(20)")
    private RegimenSalud regimen;

    @Column(name = "arl", length = 80)
    private String arl;

    @Column(name = "eps", length = 80)
    private String eps;

    @Column(name = "afp", length = 80)
    private String afp;

    @Column(name = "contacto_emergencia", length = 150)
    private String contactoEmergencia;

    @Column(name = "telefono_emergencia", length = 20)
    private String telefonoEmergencia;

    /** Documentos que el personal de E.C.M. ya recibio. */
    @ElementCollection
    @CollectionTable(name = "ficha_requisito", joinColumns = @JoinColumn(name = "id_ficha"),
            foreignKey = @ForeignKey(name = "fk_requisito_ficha", foreignKeyDefinition =
                    "foreign key (id_ficha) references ficha_inscripcion (id_ficha) on delete cascade"))
    @Column(name = "requisito", nullable = false, columnDefinition = "varchar(40)")
    @Enumerated(EnumType.STRING)
    private Set<RequisitoInscripcion> requisitosEntregados = new HashSet<>();

    /** Constructor requerido por JPA. */
    protected FichaInscripcion() {
    }

    public FichaInscripcion(Inscripcion inscripcion) {
        this.inscripcion = inscripcion;
    }

    /** Reemplaza los datos generales. */
    public void actualizar(FichaRequest d, LocalDateTime momento) {
        this.fechaActualizacion = momento;
        this.fechaNacimiento = d.fechaNacimiento();
        this.telefono = d.telefono();
        this.empresa = d.empresa();
        this.cargo = d.cargo();
        this.areaTrabajo = d.areaTrabajo();
        this.sector = d.sector();
        this.nivelEducativo = d.nivelEducativo();
        this.leeYEscribe = d.leeYEscribe();
        this.regimen = d.regimen();
        this.arl = d.arl();
        this.eps = d.eps();
        this.afp = d.afp();
        this.contactoEmergencia = d.contactoEmergencia();
        this.telefonoEmergencia = d.telefonoEmergencia();
    }

    /** Reemplaza la lista de documentos recibidos. */
    public void marcarRequisitos(Set<RequisitoInscripcion> entregados, LocalDateTime momento) {
        this.fechaActualizacion = momento;
        requisitosEntregados.clear();
        requisitosEntregados.addAll(entregados);
    }

    /** Marca o desmarca un documento sin tocar los demas. */
    public void marcarRequisito(RequisitoInscripcion requisito, boolean entregado, LocalDateTime momento) {
        this.fechaActualizacion = momento;
        if (entregado) {
            requisitosEntregados.add(requisito);
        } else {
            requisitosEntregados.remove(requisito);
        }
    }

    public Long getId() {
        return id;
    }

    public Inscripcion getInscripcion() {
        return inscripcion;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getEmpresa() {
        return empresa;
    }

    public String getCargo() {
        return cargo;
    }

    public String getAreaTrabajo() {
        return areaTrabajo;
    }

    public String getSector() {
        return sector;
    }

    public String getNivelEducativo() {
        return nivelEducativo;
    }

    public Boolean getLeeYEscribe() {
        return leeYEscribe;
    }

    public RegimenSalud getRegimen() {
        return regimen;
    }

    public String getArl() {
        return arl;
    }

    public String getEps() {
        return eps;
    }

    public String getAfp() {
        return afp;
    }

    public String getContactoEmergencia() {
        return contactoEmergencia;
    }

    public String getTelefonoEmergencia() {
        return telefonoEmergencia;
    }

    public Set<RequisitoInscripcion> getRequisitosEntregados() {
        return requisitosEntregados;
    }
}

package com.ecm.sigre.ficha.service;

import com.ecm.sigre.common.exception.RecursoNoEncontradoException;
import com.ecm.sigre.common.exception.ReglaNegocioException;
import com.ecm.sigre.cursos.dto.InscripcionResponse;
import com.ecm.sigre.cursos.model.Inscripcion;
import com.ecm.sigre.cursos.repository.InscripcionRepository;
import com.ecm.sigre.ficha.dto.ArchivoDescargado;
import com.ecm.sigre.ficha.dto.DocumentosPendientesResponse;
import com.ecm.sigre.ficha.dto.FichaResponse;
import com.ecm.sigre.ficha.dto.RevisionDocumentoRequest;
import com.ecm.sigre.ficha.model.DocumentoInscripcion;
import com.ecm.sigre.ficha.model.EstadoDocumento;
import com.ecm.sigre.ficha.model.FichaInscripcion;
import com.ecm.sigre.ficha.model.RequisitoInscripcion;
import com.ecm.sigre.ficha.model.TipoArchivo;
import com.ecm.sigre.ficha.repository.DocumentoInscripcionRepository;
import com.ecm.sigre.ficha.repository.DocumentoInscripcionRepository.Pendientes;
import com.ecm.sigre.ficha.repository.FichaSaludRepository;
import com.ecm.sigre.registro.dto.PaginaResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Documentos que respaldan los requisitos de la ficha: carga, consulta y revision. */
@Service
@Transactional(readOnly = true)
public class DocumentoService {

    private static final int TAMANO_MAXIMO = 100;

    private final DocumentoInscripcionRepository documentos;
    private final InscripcionRepository inscripciones;
    private final FichaSaludRepository salud;
    private final FichaService fichas;
    private final CifradorSalud cifrador;
    private final Clock reloj;

    public DocumentoService(DocumentoInscripcionRepository documentos, InscripcionRepository inscripciones,
                            FichaSaludRepository salud, FichaService fichas, CifradorSalud cifrador, Clock reloj) {
        this.documentos = documentos;
        this.inscripciones = inscripciones;
        this.salud = salud;
        this.fichas = fichas;
        this.cifrador = cifrador;
        this.reloj = reloj;
    }

    /**
     * Guarda el archivo de un requisito y reemplaza el anterior. Lo que sube el participante queda por revisar; lo
     * que sube el personal queda aprobado, porque ya lo tuvo a la vista.
     */
    @Transactional
    public FichaResponse cargar(Long idInscripcion, RequisitoInscripcion requisito, byte[] contenido,
                                boolean loSubeElPersonal, Long idUsuario) {
        TipoArchivo tipo = TipoArchivo.de(contenido).orElseThrow(() -> new ReglaNegocioException(
                HttpStatus.BAD_REQUEST, "El archivo debe ser un PDF o una foto JPG o PNG"));
        FichaInscripcion ficha = fichas.fichaParaCambiar(idInscripcion);
        fichas.exigirRequisito(ficha, requisito);
        if (requisito.esDeSalud() && !salud.existsByFichaInscripcionId(idInscripcion)) {
            throw conflicto("Este documento tiene datos de salud. Primero guarda la seccion Salud de la ficha con su "
                    + "autorizacion");
        }
        if (!loSubeElPersonal && ficha.getRequisitosEntregados().contains(requisito)) {
            throw conflicto("E.C.M. ya recibio este documento. Para cambiarlo, comunicate con E.C.M.");
        }
        LocalDateTime ahora = LocalDateTime.now(reloj);
        documentos.borrar(ficha.getId(), List.of(requisito));
        DocumentoInscripcion documento = new DocumentoInscripcion(ficha, requisito,
                cifrador.cifrarArchivo(ficha.getId(), requisito, contenido), tipo, contenido.length, ahora);
        if (loSubeElPersonal) {
            documento.revisar(null, idUsuario, ahora);
            ficha.marcarRequisito(requisito, true, ahora);
        }
        documentos.saveAndFlush(documento);
        return fichas.obtener(idInscripcion);
    }

    public ArchivoDescargado descargar(Long idInscripcion, RequisitoInscripcion requisito) {
        DocumentoInscripcion d = buscar(idInscripcion, requisito);
        return new ArchivoDescargado(requisito.name().toLowerCase(Locale.ROOT) + "." + d.getTipo().getExtension(),
                d.getTipo(), cifrador.descifrarArchivo(d.getFicha().getId(), requisito, d.getArchivoCifrado()));
    }

    /** Aprueba el documento, que queda como recibido, o pide corregirlo. */
    @Transactional
    public FichaResponse revisar(Long idInscripcion, RequisitoInscripcion requisito,
                                 RevisionDocumentoRequest solicitud, Long idUsuario) {
        FichaInscripcion ficha = fichas.fichaParaCambiar(idInscripcion);
        DocumentoInscripcion documento = buscar(idInscripcion, requisito);
        if (!documento.getId().equals(solicitud.idDocumento())) {
            throw conflicto("El participante cambio el documento. Abrelo de nuevo antes de revisarlo");
        }
        LocalDateTime ahora = LocalDateTime.now(reloj);
        documento.revisar(solicitud.aprobado() ? null : solicitud.motivo().trim(), idUsuario, ahora);
        ficha.marcarRequisito(requisito, solicitud.aprobado(), ahora);
        documentos.flush();
        return fichas.obtener(idInscripcion);
    }

    /**
     * Borra el archivo. El participante no puede borrar uno aprobado. El requisito sigue como recibido si lo estaba.
     */
    @Transactional
    public FichaResponse eliminar(Long idInscripcion, RequisitoInscripcion requisito, boolean esPersonal) {
        fichas.bloquear(idInscripcion);
        DocumentoInscripcion documento = buscar(idInscripcion, requisito);
        if (!esPersonal && documento.getEstado() == EstadoDocumento.APROBADO) {
            throw conflicto("E.C.M. ya aprobo este documento. Para borrarlo, comunicate con E.C.M.");
        }
        documentos.delete(documento);
        documentos.flush();
        return fichas.obtener(idInscripcion);
    }

    public PaginaResponse<DocumentosPendientesResponse> pendientes(int pagina, int tamano) {
        Page<Pendientes> encontrados = documentos.pendientes(
                PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamano, 1), TAMANO_MAXIMO)));
        Map<Long, Inscripcion> porId = inscripciones
                .findAllById(encontrados.map(Pendientes::getIdInscripcion).toList()).stream()
                .collect(Collectors.toMap(Inscripcion::getId, Function.identity()));
        return PaginaResponse.desde(encontrados.map(p -> new DocumentosPendientesResponse(
                InscripcionResponse.desde(porId.get(p.getIdInscripcion())), p.getCantidad(), p.getDesde())));
    }

    private DocumentoInscripcion buscar(Long idInscripcion, RequisitoInscripcion requisito) {
        return documentos.findByFichaInscripcionIdAndRequisito(idInscripcion, requisito).orElseThrow(() ->
                new RecursoNoEncontradoException("Ese documento no se ha cargado"));
    }

    private static ReglaNegocioException conflicto(String mensaje) {
        return new ReglaNegocioException(HttpStatus.CONFLICT, mensaje);
    }
}

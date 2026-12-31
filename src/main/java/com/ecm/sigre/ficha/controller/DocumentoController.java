package com.ecm.sigre.ficha.controller;

import com.ecm.sigre.ficha.dto.ArchivoDescargado;
import com.ecm.sigre.ficha.dto.DocumentosPendientesResponse;
import com.ecm.sigre.ficha.dto.FichaResponse;
import com.ecm.sigre.ficha.dto.RevisionDocumentoRequest;
import com.ecm.sigre.ficha.model.RequisitoInscripcion;
import com.ecm.sigre.ficha.service.DocumentoService;
import com.ecm.sigre.registro.dto.PaginaResponse;
import com.ecm.sigre.seguridad.Permisos;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/** Documentos de la ficha. Entran las mismas personas que a la ficha; solo la administracion los revisa. */
@RestController
@RequestMapping("/api")
public class DocumentoController {

    private static final String RUTA = "/inscripciones/{id}/ficha/documentos/{requisito}";

    private final DocumentoService servicio;
    private final Permisos permisos;

    public DocumentoController(DocumentoService servicio, Permisos permisos) {
        this.servicio = servicio;
        this.permisos = permisos;
    }

    @PostMapping(path = RUTA, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(FichaController.DUENO_O_ADMINISTRATIVO)
    public FichaResponse cargar(@PathVariable("id") Long id,
                                @PathVariable("requisito") RequisitoInscripcion requisito,
                                @RequestParam("archivo") MultipartFile archivo, Authentication sesion)
            throws IOException {
        return servicio.cargar(id, requisito, archivo.getBytes(), permisos.esAdministrativo(sesion),
                Permisos.idUsuario(sesion));
    }

    @GetMapping(RUTA)
    @PreAuthorize(FichaController.DUENO_O_ADMINISTRATIVO)
    public ResponseEntity<byte[]> descargar(@PathVariable("id") Long id,
                                            @PathVariable("requisito") RequisitoInscripcion requisito) {
        ArchivoDescargado archivo = servicio.descargar(id, requisito);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(archivo.tipo().getMime()))
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(archivo.nombre()).build().toString())
                .body(archivo.contenido());
    }

    @PutMapping(RUTA + "/revision")
    @PreAuthorize("@permisos.esAdministrativo(authentication)")
    public FichaResponse revisar(@PathVariable("id") Long id,
                                 @PathVariable("requisito") RequisitoInscripcion requisito,
                                 @Valid @RequestBody RevisionDocumentoRequest solicitud, Authentication sesion) {
        return servicio.revisar(id, requisito, solicitud, Permisos.idUsuario(sesion));
    }

    @DeleteMapping(RUTA)
    @PreAuthorize(FichaController.DUENO_O_ADMINISTRATIVO)
    public FichaResponse eliminar(@PathVariable("id") Long id,
                                  @PathVariable("requisito") RequisitoInscripcion requisito, Authentication sesion) {
        return servicio.eliminar(id, requisito, permisos.esAdministrativo(sesion));
    }

    /** Inscripciones con documentos por revisar. */
    @GetMapping("/documentos/pendientes")
    @PreAuthorize("@permisos.esAdministrativo(authentication)")
    public PaginaResponse<DocumentosPendientesResponse> pendientes(
            @RequestParam(name = "pagina", defaultValue = "0") int pagina,
            @RequestParam(name = "tamano", defaultValue = "20") int tamano) {
        return servicio.pendientes(pagina, tamano);
    }
}

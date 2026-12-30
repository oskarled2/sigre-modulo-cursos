package com.ecm.sigre.registro.service;

import com.ecm.sigre.common.exception.RecursoNoEncontradoException;
import com.ecm.sigre.common.exception.ReglaNegocioException;
import com.ecm.sigre.registro.dto.CertificacionResponse;
import com.ecm.sigre.registro.dto.EmpresaRequest;
import com.ecm.sigre.registro.dto.EmpresaResponse;
import com.ecm.sigre.registro.dto.PaginaResponse;
import com.ecm.sigre.registro.dto.ParticipanteResponse;
import com.ecm.sigre.registro.dto.RevisionRequest;
import com.ecm.sigre.registro.dto.VerificacionRegistroResponse;
import com.ecm.sigre.registro.model.Empresa;
import com.ecm.sigre.registro.model.EstadoCertificacion;
import com.ecm.sigre.registro.model.ProgramaFormacion;
import com.ecm.sigre.registro.model.RegistroCertificacion;
import com.ecm.sigre.registro.repository.EmpresaRepository;
import com.ecm.sigre.registro.repository.ParticipanteRepository;
import com.ecm.sigre.registro.repository.RegistroCertificacionRepository;
import com.ecm.sigre.usuarios.model.Usuario;
import com.ecm.sigre.usuarios.repository.UsuarioRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/** Consultas y correcciones del registro de certificaciones. */
@Service
@Transactional(readOnly = true)
public class RegistroService {

    /** Tope por pagina para no descargar todo el directorio en una sola consulta. */
    private static final int TAMANO_MAXIMO = 100;

    private final ParticipanteRepository participantes;
    private final RegistroCertificacionRepository registros;
    private final EmpresaRepository empresas;
    private final UsuarioRepository usuarios;
    private final Clock reloj;

    public RegistroService(ParticipanteRepository participantes, RegistroCertificacionRepository registros,
                           EmpresaRepository empresas, UsuarioRepository usuarios, Clock reloj) {
        this.participantes = participantes;
        this.registros = registros;
        this.empresas = empresas;
        this.usuarios = usuarios;
        this.reloj = reloj;
    }

    /** Directorio de personas, por documento, primer nombre o primer apellido. */
    public PaginaResponse<ParticipanteResponse> buscarParticipantes(String texto, int pagina, int tamano) {
        return PaginaResponse.desde(participantes.buscar(texto.trim(), pagina(pagina, tamano,
                Sort.by("primerApellido", "primerNombre", "id"))).map(ParticipanteResponse::desde));
    }

    /** Certificaciones de una persona del directorio. */
    public List<CertificacionResponse> certificacionesDeParticipante(Long idParticipante) {
        if (!participantes.existsById(idParticipante)) {
            throw new RecursoNoEncontradoException("No existe un participante con id " + idParticipante);
        }
        return registros.findByParticipanteIdOrderByFechaFinDesc(idParticipante).stream()
                .map(CertificacionResponse::desde).toList();
    }

    /** Certificaciones de quien tiene cuenta en SIGRE; se relacionan por el documento. */
    public List<CertificacionResponse> certificacionesDeUsuario(Long idUsuario) {
        Usuario usuario = usuarios.findById(idUsuario).orElseThrow(() ->
                new RecursoNoEncontradoException("No existe un usuario con id " + idUsuario));
        return registros.findByParticipanteNumeroDocumentoOrderByFechaFinDesc(usuario.getNumeroDocumento()).stream()
                .map(CertificacionResponse::desde).toList();
    }

    /** Listado del registro con filtros opcionales. */
    public PaginaResponse<CertificacionResponse> buscarCertificaciones(ProgramaFormacion programa,
                                                                       EstadoCertificacion estado, String numero,
                                                                       int pagina, int tamano) {
        Integer consecutivo = numero == null || numero.isBlank() ? null : consecutivo(numero);
        return PaginaResponse.desde(registros.buscar(programa, estado, consecutivo, pagina(pagina, tamano,
                Sort.by(Sort.Direction.DESC, "programa", "consecutivo", "id"))).map(CertificacionResponse::desde));
    }

    /** Datos de una certificacion para el diploma. */
    public CertificacionResponse certificacion(Long id) {
        return CertificacionResponse.desde(buscarRegistro(id));
    }

    /** Consulta publica; exige numero y documento, y el programa si el numero existe en los dos. */
    public VerificacionRegistroResponse verificar(String numeroRegistro, String numeroDocumento,
                                                  ProgramaFormacion programa) {
        String documento = numeroDocumento.toUpperCase().replaceAll("[^A-Z0-9]", "");
        List<RegistroCertificacion> encontrados = registros
                .findByConsecutivoAndParticipanteNumeroDocumento(consecutivo(numeroRegistro), documento).stream()
                .filter(r -> programa == null || r.getPrograma() == programa).toList();
        if (encontrados.stream().map(RegistroCertificacion::getPrograma).distinct().count() > 1) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "Ese numero existe en alturas y en confinados. Indica el programa");
        }
        return encontrados.stream()
                // Si el numero esta repetido para la misma persona, primero la fila valida y mas reciente
                .min(Comparator.comparing(RegistroCertificacion::getEstado)
                        .thenComparing(RegistroCertificacion::getFechaFin,
                                Comparator.nullsLast(Comparator.reverseOrder())))
                .map(r -> VerificacionRegistroResponse.desde(r, LocalDate.now(reloj)))
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No hay una certificacion con ese numero y ese documento"));
    }

    /** Aprueba, anula o deja en revision un registro. */
    @Transactional
    public CertificacionResponse revisar(Long id, RevisionRequest solicitud) {
        RegistroCertificacion registro = buscarRegistro(id);
        if (solicitud.estado() == EstadoCertificacion.VALIDA && (registro.getParticipante() == null
                || registro.getNivel() == null || registro.getFechaFin() == null)) {
            throw new ReglaNegocioException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "No se puede validar: faltan la persona, el nivel o la fecha final");
        }
        registro.cambiarEstado(solicitud.estado(), solicitud.observacion().trim());
        return CertificacionResponse.desde(registro);
    }

    /** Empresas por nombre. */
    public PaginaResponse<EmpresaResponse> buscarEmpresas(String nombre, int pagina, int tamano) {
        return PaginaResponse.desde(empresas.findByNombreContainingIgnoreCase(nombre.trim(),
                pagina(pagina, tamano, Sort.by("nombre", "id"))).map(EmpresaResponse::desde));
    }

    /** Completa el NIT y el representante legal, que el historial no trae. */
    @Transactional
    public EmpresaResponse actualizarEmpresa(Long id, EmpresaRequest solicitud) {
        Empresa empresa = empresas.findById(id).orElseThrow(() ->
                new RecursoNoEncontradoException("No existe una empresa con id " + id));
        if (solicitud.nit() != null && empresas.existsByNitAndIdNot(solicitud.nit(), id)) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT, "Otra empresa ya tiene el NIT " + solicitud.nit());
        }
        empresa.actualizar(solicitud.nombre().trim(), solicitud.nit(), solicitud.representanteLegal());
        return EmpresaResponse.desde(empresa);
    }

    private RegistroCertificacion buscarRegistro(Long id) {
        return registros.findById(id).orElseThrow(() ->
                new RecursoNoEncontradoException("No existe una certificacion con id " + id));
    }

    private static Integer consecutivo(String numero) {
        String digitos = numero.replaceAll("\\D", "");
        if (digitos.isEmpty() || digitos.length() > 9) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST, "El numero tiene la forma ECM34728");
        }
        return Integer.valueOf(digitos);
    }

    private static PageRequest pagina(int pagina, int tamano, Sort orden) {
        return PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamano, 1), TAMANO_MAXIMO), orden);
    }
}

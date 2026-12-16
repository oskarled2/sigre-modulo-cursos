package com.ecm.sigre.cursos.model;

import com.ecm.sigre.usuarios.model.AfiliacionArl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reglas de negocio de los cursos de Trabajo Seguro en Alturas (Resolucion 4272 de 2021).
 *
 * <p>Salen del levantamiento de requisitos (RF-01 a RF-03), del script de base de datos
 * y del plan de pruebas. Son las mismas reglas que aplica el frontend en su modo de
 * demostracion ({@code src/app/models/reglas.ts}).</p>
 */
public final class ReglasTsa {

    /** RF-02: cada pista de entrenamiento admite como maximo 15 personas. */
    public static final int AFORO_MAXIMO_PISTA = 15;

    /** Nota maxima de la escala (DECIMAL(4,2) entre 0 y 10). */
    public static final BigDecimal NOTA_MAXIMA = BigDecimal.TEN;

    /** Nota definitiva minima para aprobar y recibir el certificado. */
    public static final BigDecimal NOTA_MINIMA_APROBACION = BigDecimal.valueOf(7);

    private static final Pattern PATRON_QR = Pattern.compile("^SIGRE-INS-(\\d+)-(\\d+)$", Pattern.CASE_INSENSITIVE);

    private ReglasTsa() {
    }

    /**
     * Indica si el curso es de alturas y por tanto exige ARL nivel V.
     *
     * @param nombreCurso nombre del curso
     * @return {@code true} si el curso exige ARL
     */
    public static boolean requiereArl(String nombreCurso) {
        String nombre = nombreCurso.toLowerCase(Locale.ROOT);
        return nombre.contains("altura") || nombre.contains("tsa");
    }

    /**
     * Meses de vigencia del certificado: 12 el reentrenamiento y 18 los demas cursos.
     *
     * @param nombreCurso nombre del curso
     * @return meses de vigencia
     */
    public static int vigenciaMeses(String nombreCurso) {
        return nombreCurso.toLowerCase(Locale.ROOT).contains("reentrenamiento") ? 12 : 18;
    }

    /**
     * RF-01: la ARL debe ser nivel V y cubrir todas las fechas del curso.
     *
     * @param arl   afiliacion del usuario (vacia si no tiene)
     * @param curso curso al que se inscribe
     * @return el motivo del rechazo, o vacio si cumple
     */
    public static Optional<String> motivoRechazoArl(Optional<AfiliacionArl> arl, CursoEvento curso) {
        if (!requiereArl(curso.getNombre())) {
            return Optional.empty();
        }
        if (arl.isEmpty()) {
            return Optional.of("No tienes una afiliacion a ARL registrada. Es obligatoria para los cursos de alturas.");
        }
        AfiliacionArl a = arl.get();
        if (!"V".equals(a.getNivelRiesgo())) {
            return Optional.of("Tu ARL (" + a.getNombreArl() + ") es nivel " + a.getNivelRiesgo()
                    + "; los cursos de alturas exigen nivel V.");
        }
        if (a.getFechaInicioCobertura().isAfter(curso.getFechaInicio().toLocalDate())
                || a.getFechaFinCobertura().isBefore(curso.getFechaFin().toLocalDate())) {
            return Optional.of("La cobertura de tu ARL (hasta " + a.getFechaFinCobertura()
                    + ") no cubre todas las fechas del curso.");
        }
        return Optional.empty();
    }

    /**
     * Contenido del codigo QR de una inscripcion.
     *
     * @param idInscripcion identificador de la inscripcion
     * @param idUsuario     identificador del participante
     * @return texto del QR
     */
    public static String codigoQr(Long idInscripcion, Long idUsuario) {
        return "SIGRE-INS-" + idInscripcion + "-" + idUsuario;
    }

    /**
     * Lee un codigo QR de SIGRE.
     *
     * @param texto texto leido por el escaner
     * @return arreglo {idInscripcion, idUsuario}, o vacio si el formato no es valido
     */
    public static Optional<long[]> leerCodigoQr(String texto) {
        if (texto == null) {
            return Optional.empty();
        }
        Matcher m = PATRON_QR.matcher(texto.trim());
        if (!m.matches()) {
            return Optional.empty();
        }
        return Optional.of(new long[]{Long.parseLong(m.group(1)), Long.parseLong(m.group(2))});
    }

    /**
     * Nota definitiva = (teorica + practica) / 2, con dos decimales.
     *
     * @param teorica  nota teorica
     * @param practica nota practica
     * @return nota definitiva
     */
    public static BigDecimal notaDefinitiva(BigDecimal teorica, BigDecimal practica) {
        return teorica.add(practica).divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
    }

    /**
     * Calcula el hash SHA-256 en hexadecimal.
     *
     * @param texto texto a resumir
     * @return hash en hexadecimal (64 caracteres)
     */
    public static String sha256(String texto) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no esta disponible", e);
        }
    }
}

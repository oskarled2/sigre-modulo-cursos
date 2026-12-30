package com.ecm.sigre.registro.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Carga el historial ya depurado por {@code herramientas/depurar_historial.py}. Solo se activa con la propiedad
 * {@code sigre.importar-historial}. Todo va en una transaccion y repetirlo no duplica datos.
 */
@Component
@Order(3)
@ConditionalOnProperty("sigre.importar-historial")
public class ImportadorHistorial implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(ImportadorHistorial.class);
    private static final int LOTE = 1000;
    private static final List<String> COLUMNAS = List.of("clave_origen", "programa", "numero_registro", "consecutivo",
            "tipo_documento", "numero_documento", "primer_nombre", "segundo_nombre", "primer_apellido",
            "segundo_apellido", "genero", "pais_nacimiento", "fecha_nacimiento", "nivel_educativo", "nivel",
            "fecha_inicio", "fecha_fin", "empresa_clave", "empresa", "empleador", "sector", "cargo", "area_trabajo",
            "arl", "entrenador", "estado", "observacion");

    private final JdbcTemplate jdbc;
    private final Path archivo;

    public ImportadorHistorial(JdbcTemplate jdbc, @Value("${sigre.importar-historial}") String archivo) {
        this.jdbc = jdbc;
        this.archivo = Path.of(archivo);
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        List<Map<String, String>> filas = leer();
        Set<String> cargadas = new HashSet<>(jdbc.queryForList(
                "select clave_origen from registro_certificacion", String.class));
        filas.removeIf(f -> cargadas.contains(f.get("clave_origen")));

        Map<String, Long> empresas = guardarNuevos(filas, "empresa_clave", "empresa", "id_empresa", "clave",
                Map.of("clave", "empresa_clave", "nombre", "empresa"));
        Map<String, String> columnasPersona = new LinkedHashMap<>();
        for (String c : COLUMNAS.subList(4, 14)) {
            columnasPersona.put(c, c);
        }
        Map<String, Long> personas = guardarNuevos(filas, "numero_documento", "participante", "id_participante",
                "numero_documento", columnasPersona);
        Map<String, Long> niveles = mapa("select codigo, id_nivel from nivel_formacion");

        List<Object[]> registros = new ArrayList<>();
        for (Map<String, String> f : filas) {
            if (f.get("nivel") != null && !niveles.containsKey(f.get("nivel"))) {
                throw new IllegalStateException("Nivel desconocido en " + f.get("clave_origen") + ": " + f.get("nivel"));
            }
            registros.add(new Object[]{f.get("clave_origen"), f.get("programa"), f.get("numero_registro"),
                    f.get("consecutivo"), personas.get(f.get("numero_documento")), niveles.get(f.get("nivel")),
                    empresas.get(f.get("empresa_clave")), f.get("fecha_inicio"), f.get("fecha_fin"),
                    f.get("empleador"), f.get("sector"), f.get("cargo"), f.get("area_trabajo"), f.get("arl"),
                    f.get("entrenador"), f.get("estado"), f.get("observacion")});
        }
        insertar("insert into registro_certificacion (clave_origen, programa, numero_registro, consecutivo, "
                + "id_participante, id_nivel, id_empresa, fecha_inicio, fecha_fin, empleador, sector, cargo, "
                + "area_trabajo, arl, entrenador, estado, observacion) values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                registros);
        LOG.info("Historial importado: {} certificaciones nuevas, {} ya estaban", registros.size(), cargadas.size());
    }

    private List<Map<String, String>> leer() throws IOException {
        List<String> lineas = Files.readAllLines(archivo, StandardCharsets.UTF_8);
        if (lineas.isEmpty() || !List.of(lineas.get(0).split("\t", -1)).equals(COLUMNAS)) {
            throw new IllegalStateException("El archivo del historial no tiene las columnas esperadas");
        }
        List<Map<String, String>> filas = new ArrayList<>();
        for (int i = 1; i < lineas.size(); i++) {
            String[] valores = lineas.get(i).split("\t", -1);
            if (valores.length != COLUMNAS.size()) {
                throw new IllegalStateException("La linea " + (i + 1) + " no tiene " + COLUMNAS.size() + " columnas");
            }
            Map<String, String> fila = new HashMap<>();
            for (int c = 0; c < valores.length; c++) {
                fila.put(COLUMNAS.get(c), valores[c].isEmpty() ? null : valores[c]);
            }
            filas.add(fila);
        }
        return filas;
    }

    /** Inserta las empresas o personas que no existan y devuelve su identificador por clave. */
    private Map<String, Long> guardarNuevos(List<Map<String, String>> filas, String campoClave, String tabla,
                                            String columnaId, String columnaClave, Map<String, String> columnas) {
        String consulta = "select " + columnaClave + ", " + columnaId + " from " + tabla;
        Map<String, Long> existentes = mapa(consulta);
        Map<String, Object[]> nuevos = new LinkedHashMap<>();
        for (Map<String, String> f : filas) {
            String clave = f.get(campoClave);
            if (clave != null && !existentes.containsKey(clave)) {
                nuevos.putIfAbsent(clave, columnas.values().stream().map(f::get).toArray());
            }
        }
        insertar("insert into " + tabla + " (" + String.join(", ", columnas.keySet()) + ") values ("
                + String.join(",", java.util.Collections.nCopies(columnas.size(), "?")) + ")",
                new ArrayList<>(nuevos.values()));
        return mapa(consulta);
    }

    private void insertar(String sql, List<Object[]> datos) {
        for (int i = 0; i < datos.size(); i += LOTE) {
            jdbc.batchUpdate(sql, datos.subList(i, Math.min(i + LOTE, datos.size())));
        }
    }

    private Map<String, Long> mapa(String sql) {
        Map<String, Long> resultado = new HashMap<>();
        jdbc.query(sql, rs -> {
            resultado.put(rs.getString(1), rs.getLong(2));
        });
        return resultado;
    }
}

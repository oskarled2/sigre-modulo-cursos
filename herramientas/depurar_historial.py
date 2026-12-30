"""Limpia los registros de certificaciones de E.C.M. (Excel) y los deja listos para importar en SIGRE.

Uso: python herramientas/depurar_historial.py <registro_alturas.xlsx> <registro_confinados.xlsx> <carpeta_salida>
Requiere openpyxl. Los Excel no se modifican. La salida tiene datos personales: guardela fuera del repositorio.

Salida:
  historial.tsv      una fila por certificacion, para la propiedad sigre.importar-historial
  por_revisar.csv    filas dudosas con el motivo, para que E.C.M. las confirme
"""
import csv
import difflib
import os
import re
import sys
import unicodedata
from collections import Counter, defaultdict
from datetime import date, datetime

import openpyxl

COLUMNAS = """clave_origen programa numero_registro consecutivo tipo_documento numero_documento primer_nombre
segundo_nombre primer_apellido segundo_apellido genero pais_nacimiento fecha_nacimiento nivel_educativo nivel
fecha_inicio fecha_fin empresa_clave empresa empleador sector cargo area_trabajo arl entrenador estado
observacion""".split()

NIVELES = {
    "ALTURAS": {
        "REENTRENAMIENTO": "ALT_REENTRENAMIENTO", "AUTORIZADO": "ALT_AUTORIZADO", "AVANZADO": "ALT_AVANZADO",
        "COORDINADOR": "ALT_COORDINADOR", "ACOORDINADOR": "ALT_ACT_COORDINADOR",
        "ACCOORDINADOR": "ALT_ACT_COORDINADOR", "BASICOOPERATIVO": "ALT_BASICO_OPERATIVO",
        "BASICOADMINISTRATIVO": "ALT_BASICO_ADMINISTRATIVO", "JEFEDEAREA": "ALT_JEFE_AREA",
        "ADMINISTRATIVOJEFEDEAREA": "ALT_JEFE_AREA",
    },
    "CONFINADOS": {
        "TRABAJADORENTRANTE": "EC_ENTRANTE", "ENTRANTE": "EC_ENTRANTE", "TRANAJADORENTRANTE": "EC_ENTRANTE",
        "VIGIA": "EC_VIGIA", "SUPERVISOR": "EC_SUPERVISOR", "ADMINISTRADOR": "EC_ADMINISTRADOR",
        "ADMINISTRADORENESPACIOSCONFINADOS": "EC_ADMINISTRADOR", "ADMINISTRADORENESPACIOSCONFINADO": "EC_ADMINISTRADOR",
    },
}
TIPOS = {"CC": "CC", "CE": "CE", "PPT": "PPT", "PT": "PPT", "PEP": "PEP",
         "PP": "PASAPORTE", "PA": "PASAPORTE", "P": "PASAPORTE", "PASAPORTE": "PASAPORTE"}
ARL = [("SURA", "SURA"), ("POSITIVA", "POSITIVA"), ("POSTIVA", "POSITIVA"), ("COLPATRIA", "AXA COLPATRIA"),
       ("BOLIVAR", "SEGUROS BOLIVAR"), ("COLMENA", "COLMENA"), ("LIBERTY", "LIBERTY"),
       ("EQUIDAD", "LA EQUIDAD"), ("ALFA", "SEGUROS ALFA"), ("AURORA", "SEGUROS AURORA")]
SECTORES = [("CONS", "CONSTRUCCION"), ("INDUS", "INDUSTRIAL"), ("COMERCIO", "COMERCIO Y SERVICIO"),
            ("TRANSP", "TRANSPORTE"), ("TELECOM", "TELECOMUNICACIONES"), ("MINER", "MINERO Y ENERGETICO"),
            ("AGRO", "AGROPECUARIO"), ("EDUC", "EDUCACION"), ("FINAN", "FINANCIERO")]
ANULADO = re.compile(r"ANULAD|ELIMINAD")
LIMITES = {"primer_nombre": 60, "segundo_nombre": 60, "primer_apellido": 60, "segundo_apellido": 60,
           "pais_nacimiento": 60, "nivel_educativo": 60, "empresa": 200, "empresa_clave": 150, "empleador": 150,
           "cargo": 100, "area_trabajo": 60, "entrenador": 100, "observacion": 300}


def texto(valor):
    """Texto en mayusculas, en una linea y sin espacios de mas."""
    limpio = " ".join(str(valor if valor is not None else "").split()).upper()
    return "" if limpio in ("NONE", "N/A", "NA", "-", "0") else limpio


def clave(valor):
    """Solo letras y numeros, sin tildes; sirve para comparar nombres escritos de varias formas."""
    sin_tildes = unicodedata.normalize("NFKD", texto(valor)).encode("ascii", "ignore").decode()
    return re.sub(r"[^A-Z0-9]", "", sin_tildes)


def clave_empresa(valor):
    k = clave(valor)
    corta = re.sub(r"(SAS|LTDA|SA|EU)$", "", k)
    return corta if len(corta) >= 3 else k


def fecha(valor):
    """Fecha del Excel; si es texto solo se acepta si solo se puede leer de una forma razonable (dia/mes/ano)."""
    if isinstance(valor, datetime):
        return valor.date()
    m = re.fullmatch(r"(\d{1,2})[/-](\d{1,2})[/-](\d{4})", str(valor or "").strip())
    if not m:
        return None
    dia, mes, anio = map(int, m.groups())
    if mes > 12:
        dia, mes = mes, dia
    try:
        return date(anio, mes, dia)
    except ValueError:
        return None


def por_patron(valor, patrones):
    k = clave(valor)
    return next((nombre for patron, nombre in patrones if patron in k), "")


def leer(ruta, hoja, programa, hoy):
    libro = openpyxl.load_workbook(ruta, read_only=True, data_only=True)
    vacias = 0
    for n, celdas in enumerate(libro[hoja].iter_rows(min_row=3, max_col=22, values_only=True), start=3):
        c = list(celdas) + [None] * (22 - len(celdas))
        registro = texto(c[1])
        m = re.search(r"ECM\s*0*(\d{1,6})", registro)
        if not m:
            vacias += 1
            if vacias > 3000:
                break
            continue
        vacias = 0
        if not texto(c[3]) and not texto(c[4]):
            continue  # numero reservado sin persona
        yield fila(c, n, registro, m.group(1), programa, hoy)
    libro.close()


def fila(c, n, registro, consecutivo, programa, hoy):
    motivos, notas = [], []
    documento_original = texto(c[3])
    anulada = any(ANULADO.search(texto(c[i])) for i in (1, 2, 3, 4, 8))
    documento = clave(ANULADO.sub("", documento_original.replace("ANULADA", "").replace("ANULADO", "")))
    documento = re.sub(r"^NO(?=\d)", "", documento)
    tipo = TIPOS.get(clave(c[2]))
    if re.search(r"[A-Z]", documento):
        if tipo in (None, "CC"):
            tipo = "PASAPORTE"
    if not re.fullmatch(r"[A-Z]{0,3}\d{5,15}", documento):
        motivos.append("documento no valido")
        documento = ""
    elif tipo in ("CC", "CE") and len(documento) > 10:
        motivos.append("documento con demasiados digitos")
    if tipo is None:
        tipo = "CC"
        motivos.append("tipo de documento no reconocido")
    if re.search(r"RETIRAD|APLAZAD", registro):
        motivos.append("marcada como " + registro.split()[-1].lower())

    nivel = NIVELES[programa].get(clave(c[14]), "")
    if not nivel:
        motivos.append("nivel no reconocido")
    inicio, fin = fecha(c[15]), fecha(c[16])
    for nombre, valor in (("inicial", inicio), ("final", fin)):
        if valor is None:
            motivos.append(f"fecha {nombre} no valida")
        elif valor > hoy or valor.year < 2010:
            motivos.append(f"fecha {nombre} fuera de rango")
    if inicio and fin and not 0 <= (fin - inicio).days <= 45:
        motivos.append("las fechas no cuadran entre si")

    nacimiento = fecha(c[10])
    if nacimiento and not 14 <= hoy.year - nacimiento.year <= 95:
        nacimiento = None
    if nacimiento is None and texto(c[10]):
        notas.append("fecha de nacimiento no valida")
    if not clave(c[4]) or not clave(c[6]):
        motivos.append("nombre incompleto")
        documento = ""

    arl = por_patron(c[20], ARL)
    if not arl and texto(c[20]):
        notas.append("ARL no reconocida")
    empresa_clave = clave_empresa(c[17])
    genero = texto(c[8])
    datos = dict(
        clave_origen=f"{programa}-{n}", programa=programa, numero_registro=f"ECM{consecutivo}",
        consecutivo=consecutivo, tipo_documento=tipo, numero_documento=documento, primer_nombre=texto(c[4]),
        segundo_nombre=texto(c[5]), primer_apellido=texto(c[6]), segundo_apellido=texto(c[7]),
        genero=genero if genero in ("M", "F") else "", pais_nacimiento=texto(c[9]),
        fecha_nacimiento=nacimiento or "", nivel_educativo=texto(c[11]), nivel=nivel, fecha_inicio=inicio or "",
        fecha_fin=fin or "", empresa_clave=empresa_clave, empresa=texto(c[17]) if empresa_clave else "",
        empleador=texto(c[19]), sector=por_patron(c[18], SECTORES), cargo=texto(c[13]), area_trabajo=texto(c[12]),
        arl=arl, entrenador=texto(c[21]))
    return datos, motivos, notas, anulada


def nombre_completo(d):
    return clave(d["primer_nombre"] + d["segundo_nombre"] + d["primer_apellido"] + d["segundo_apellido"])


def comparar_entre_filas(filas):
    """Detecta numeros repetidos y documentos usados con nombres de personas distintas."""
    veces = Counter((d["programa"], d["consecutivo"]) for d, _, _, _ in filas)
    por_documento = defaultdict(list)
    for item in filas:
        if veces[(item[0]["programa"], item[0]["consecutivo"])] > 1:
            item[1].append("numero de registro repetido")
        if item[0]["numero_documento"]:
            por_documento[item[0]["numero_documento"]].append(item)
    for items in por_documento.values():
        nombres = {nombre_completo(i[0]) for i in items}
        if len(nombres) > 1:
            base = nombre_completo(items[-1][0])
            if any(difflib.SequenceMatcher(None, base, x).ratio() < 0.6 for x in nombres):
                for i in items:
                    i[1].append("el mismo documento aparece con otro nombre")
        # Los datos personales se toman de la fila mas reciente del documento
        for campo in COLUMNAS[4:14]:
            valor = next((i[0][campo] for i in reversed(items) if i[0][campo]), "")
            for i in items:
                i[0].setdefault("persona", {})[campo] = valor


def main(alturas, confinados, salida):
    hoy = date.today()
    filas = list(leer(alturas, "ECM REGISTRO", "ALTURAS", hoy))
    filas += leer(confinados, "CONFINADOS (2)", "CONFINADOS", hoy)
    comparar_entre_filas(filas)
    os.makedirs(salida, exist_ok=True)
    estados, razones = Counter(), Counter()
    with open(os.path.join(salida, "historial.tsv"), "w", encoding="utf-8", newline="\n") as f, \
            open(os.path.join(salida, "por_revisar.csv"), "w", encoding="utf-8-sig", newline="") as g:
        f.write("\t".join(COLUMNAS) + "\n")
        informe = csv.writer(g, delimiter=";")
        informe.writerow(["Programa", "Fila del Excel", "Registro", "Documento", "Nombre", "Motivo"])
        for datos, motivos, notas, anulada in filas:
            estado = "ANULADA" if anulada else "POR_REVISAR" if motivos else "VALIDA"
            estados[(datos["programa"], estado)] += 1
            nombre = " ".join(datos[k] for k in COLUMNAS[6:10] if datos[k])
            if estado == "POR_REVISAR":
                razones.update(motivos)
                informe.writerow([datos["programa"], datos["clave_origen"].split("-")[1], datos["numero_registro"],
                                  datos["numero_documento"], nombre, ", ".join(motivos)])
            persona = datos.pop("persona", None)
            datos.update(persona or {})
            datos.update(estado=estado, observacion="; ".join(motivos + notas))
            f.write("\t".join(str(datos[k])[:LIMITES.get(k, 999)] for k in COLUMNAS) + "\n")
    print("Certificaciones:", len(filas))
    print("Personas:", len({d["numero_documento"] for d, *_ in filas if d["numero_documento"]}))
    print("Empresas:", len({d["empresa_clave"] for d, *_ in filas if d["empresa_clave"]}))
    for (programa, estado), n in sorted(estados.items()):
        print(f"  {programa} {estado}: {n}")
    for motivo, n in razones.most_common():
        print(f"  por revisar, {motivo}: {n}")


if __name__ == "__main__":
    if len(sys.argv) != 4:
        sys.exit(__doc__)
    main(*sys.argv[1:])

# SIGRE - Módulo de cursos/eventos e inscripciones

**Evidencia:** GA7-220501096-AA3-EV01 - Codificación de módulos del software Stand alone, web y móvil de acuerdo al proyecto a desarrollar
**Aprendiz:** Oscar Ramón Ledesma Puello - Tecnólogo en Análisis y Desarrollo de Software (SENA), ficha 3134533
**Proyecto:** SIGRE (Sistema de Gestión de Registro para Eventos) - E.C.M. Training Center S.A.S.

## 1. Descripción

Módulo **backend web** del SIGRE, desarrollado con **Spring Boot**. Cubre la gestión de los cursos/eventos de la academia y la inscripción de los asistentes con **control de aforo**, que es la regla de seguridad más crítica del sistema (no se puede superar el cupo máximo de una pista de entrenamiento).

Ofrece una API REST con las cuatro operaciones del CRUD (**inserción, consulta, actualización y eliminación**) sobre cursos, y las operaciones de inscripción: inscribirse, cancelar, ver mis inscripciones y ver los asistentes de un curso.

El módulo se construyó a partir de los artefactos del proyecto:

| Artefacto | Qué se tomó de él |
|---|---|
| Diagrama de clases (GA4-220501095-AA2-EV04) | Clases `Rol`, `Usuario`, `Instructor`, `CursoEvento`, `Inscripcion`, sus relaciones y métodos (`validarLicencia`, `obtenerAforoDisponible`, `deshabilitar`, `cancelar`) |
| Modelo lógico y diccionario de datos (GA4-220501095-AA1-EV02) | Tablas, columnas, tipos, restricciones UNIQUE y llaves foráneas; bloqueo de filas para evitar la sobreventa de cupos |
| Arquitectura (GA4-220501095-AA2-EV05) | Arquitectura en capas y patrones: inyección de dependencias por constructor, Repository, DTO, Singleton (beans de Spring), manejador global de excepciones y bloqueo pesimista |
| Historias de usuario (GA2-220501093-AA1-EV03) | HU-05 a HU-11 con sus criterios de aceptación |
| Requisitos (GA1-220501092-AA4-EV01) | RF-01 a RF-05 y RF-10 a RF-13 |

## 2. Tecnologías

| Componente | Tecnología |
|---|---|
| Framework | Spring Boot 3.2 (Spring Web, Spring Data JPA, Bean Validation) |
| Lenguaje | Java 17 |
| Almacenamiento de datos | MySQL 8 (InnoDB) en producción; H2 en memoria para desarrollo y pruebas; acceso con JPA/Hibernate |
| Construcción y dependencias | Maven |
| Pruebas | JUnit 5, Mockito, MockMvc |
| Seguridad | Spring Security con token JWT, permisos por rol y BCrypt para las contraseñas |
| Control de versiones | Git (local) y GitHub (remoto), con Git Flow simplificado |

## 3. Estructura del proyecto

```
sigre-modulo-cursos/
├── pom.xml
├── README.md
├── docs/
│   ├── script_base_datos.sql      (script opcional de MySQL, según el diccionario de datos)
│   └── peticiones.http            (ejemplos de peticiones para probar la API)
└── src/
    ├── main/java/com/ecm/sigre/
    │   ├── SigreApplication.java
    │   ├── common/exception/     excepciones y manejador global
    │   ├── config/               carga de roles y datos de demostración
    │   ├── usuarios/             Rol, Usuario, Instructor (entidades de apoyo) y sus repositorios
    │   └── cursos/
    │       ├── controller/       CursoEventoController, InscripcionController
    │       ├── service/          CursoEventoService, InscripcionService (reglas de negocio)
    │       ├── repository/       CursoEventoRepository, InscripcionRepository
    │       ├── specification/    búsqueda dinámica de cursos
    │       ├── model/            CursoEvento, Inscripcion y sus estados
    │       └── dto/              objetos de entrada y salida de la API
    ├── main/resources/           application.properties, application-dev.properties
    └── test/java/...             pruebas de repositorios, servicios y controladores
```

Arquitectura en capas: **controller → service → repository → base de datos**. Las entidades nunca se exponen al cliente: la API usa DTO.

## 4. Requisitos

- JDK 17 o superior
- Maven 3.9 o superior
- MySQL 8 (solo para el perfil de producción; el perfil `dev` usa H2 y no requiere instalación)

## 5. Cómo ejecutar

### Opción A: H2 en memoria con datos de demostración (más rápida)

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Se cargan los 4 roles y estos datos de demostración (contraseña de todos: `Sigre2026*`, guardada con BCrypt):

| id | Usuario | Rol |
|---|---|---|
| 1 | admin@ecm.com | ADMIN |
| 2 | instructor@ecm.com | INSTRUCTOR (instructor id = 1, licencia SST vigente) |
| 3 | maria.perez@correo.com | ASISTENTE |
| 4 | juan.gomez@correo.com | ASISTENTE |


### Opción B: MySQL

1. Tener MySQL en ejecución en el puerto 3306. La base `sigre_db` se crea sola (también se puede usar `docs/script_base_datos.sql`).
2. Definir las credenciales con variables de entorno (Git Bash). Con `SIGRE_DATOS_DEMO=true` se cargan los datos de demostración la primera vez:

```bash
export DB_USER=root
export DB_PASSWORD=su_contraseña
export SIGRE_DATOS_DEMO=true
mvn spring-boot:run
```

La API queda en `http://localhost:8080/api`.

### Opción C: MySQL con el historial real de E.C.M.

Los Excel y los archivos depurados tienen datos personales (Ley 1581 de 2012): se guardan fuera del repositorio.

1. Depurar los Excel (requiere Python y `openpyxl`). Deja `historial.tsv` y `por_revisar.csv` en la carpeta indicada:

```bash
python herramientas/depurar_historial.py <registro_alturas.xlsx> <registro_confinados.xlsx> ../datos_privados
```

2. Iniciar el backend con una base nueva, sin datos de demostración. El administrador solo se crea si no hay usuarios, y repetir la importación no duplica filas:

```bash
export DB_USER=root DB_PASSWORD=su_contraseña
export SIGRE_JWT_SECRETO=texto_aleatorio_de_32_caracteres_o_mas
export SIGRE_SALUD_LLAVE=llave_generada_una_sola_vez
export SIGRE_ADMIN_CORREO=correo_del_administrador SIGRE_ADMIN_CLAVE=clave_de_12_caracteres_o_mas
mvn spring-boot:run -Dspring-boot.run.arguments=--sigre.importar-historial=../datos_privados/historial.tsv
```

### Ejecutar las pruebas

```bash
mvn test
```

## 6. Endpoints

| Método | Ruta | Descripción | Respuestas |
|---|---|---|---|
| POST | `/api/cursos` | Crear un curso (HU-05) | 201, 400, 404, 409 |
| GET | `/api/cursos` | Listar y buscar por `nombre`, `lugar`, `desde`, `hasta`, `estado` (HU-08) | 200 |
| GET | `/api/cursos/{id}` | Detalle de un curso con su aforo disponible | 200, 404 |
| PUT | `/api/cursos/{id}` | Editar un curso (HU-06) | 200, 400, 404, 409 |
| PATCH | `/api/cursos/{id}/diploma` | Elegir el diseño del diploma: `ECM` o `AZUL` (solo administración) | 200, 400, 404 |
| PATCH | `/api/cursos/{id}/cancelar` | Cancelar (deshabilitar) un curso | 200, 404 |
| DELETE | `/api/cursos/{id}` | Eliminar un curso que no ha iniciado (HU-07) | 204, 404, 409 |
| POST | `/api/cursos/{idCurso}/inscripciones` | Inscribirse a un curso con control de aforo (HU-09) | 201, 400, 404, 409 |
| GET | `/api/cursos/{idCurso}/inscripciones` | Ver los asistentes inscritos (RF-05) | 200, 404 |
| GET | `/api/usuarios/{idUsuario}/inscripciones` | Ver mis inscripciones (HU-11) | 200, 404 |
| PATCH | `/api/inscripciones/{id}/cancelar` | Cancelar una inscripción y liberar el cupo (HU-10) | 200, 404, 409 |
| GET | `/api/usuarios/{idUsuario}/arl` | Afiliación a ARL del usuario (RF-01) | 200, 404 |
| POST | `/api/asistencias` | Registrar asistencia con el código QR `SIGRE-INS-{idInscripcion}-{idUsuario}` (RF-03) | 200, 400, 404, 409 |
| POST | `/api/inscripciones/{id}/evaluacion` | Registrar notas teórica y práctica; si aprueba, emite el certificado | 200, 400, 404, 409, 422 |
| GET | `/api/inscripciones/{id}/diploma` | Datos para imprimir el diploma (titular, su instructor y administración) | 200, 403, 404, 409 |
| GET | `/api/certificados?buscar=&vigente=&pagina=&tamano=` | Certificados emitidos: la administración ve todos; el instructor, los de sus cursos | 200, 403 |
| GET | `/api/certificados/{numero}/verificacion` | Verificación pública: existe, no fue alterado (SHA-256) y está vigente | 200, 404, 429 |

**Seguridad:** todas las rutas piden `Authorization: Bearer <token>`, salvo el login, las dos verificaciones y las de `/api/publico`. Sin token responden 401 y sin permiso, 403. Un asistente solo ve y cambia lo suyo, y un instructor solo entra a los cursos que tiene a cargo. El rol y el estado de la cuenta se revisan en cada petición: desactivar a alguien o cambiarle el rol tiene efecto inmediato. Las verificaciones públicas admiten 30 consultas por dirección IP y 10 fallos por documento cada 15 minutos; si se pasan, responden 429. Si el backend se publica detrás de un proxy, hay que definir `server.forward-headers-strategy=native` para que se cuente la IP real.

| Método | Ruta | Descripción | Acceso |
|---|---|---|---|
| POST | `/api/auth/login` | `{ correo, clave }` → token de 8 horas, rol e `idInstructor` si la cuenta es de un instructor; 5 fallos bloquean el correo 15 minutos | Público |
| POST | `/api/auth/clave` | `{ actual, nueva }` → cambia la clave propia, cierra las demás sesiones y entrega un token nuevo | Cualquier sesión |
| GET | `/api/usuarios?rol=&buscar=&activo=&pagina=&tamano=` | Cuentas de participantes (`rol=ASISTENTE`) o instructores (`rol=INSTRUCTOR`) | Administrador, coordinador |
| POST | `/api/usuarios` | Crear una cuenta. Los instructores llevan `licencia`; los participantes, opcionalmente, `arl`. Responde una clave temporal que solo se muestra esa vez | Administrador, coordinador |
| PUT | `/api/usuarios/{id}` | Corregir los datos; el rol no cambia | Administrador, coordinador |
| PATCH | `/api/usuarios/{id}/estado` | `{ activo }`; al desactivar se cierran sus sesiones | Administrador, coordinador |
| POST | `/api/usuarios/{id}/clave-temporal` | Clave nueva para quien la olvidó | Administrador, coordinador |
| POST | `/api/certificaciones/verificacion` | `{ numeroRegistro, numeroDocumento, programa }`; deben coincidir número y documento. `programa` es opcional y se pide (409) si el número existe en alturas y en confinados. Responde 429 si se supera el límite de consultas | Público |
| GET | `/api/participantes?buscar=&pagina=&tamano=` | Directorio de personas certificadas | Administrador, coordinador |
| GET | `/api/participantes/{id}/certificaciones` | Certificaciones de una persona | Administrador, coordinador |
| GET | `/api/usuarios/{id}/certificaciones` | Mis certificaciones | El mismo usuario, administrador, coordinador |
| GET | `/api/certificaciones?programa=&estado=&numero=` | Registro de certificaciones | Administrador, coordinador |
| GET | `/api/certificaciones/{id}` | Datos para el diploma | Administrador, coordinador |
| PATCH | `/api/certificaciones/{id}/estado` | Resolver una fila dudosa o anular: `{ estado, observacion }` | Administrador, coordinador |
| GET, PUT | `/api/empresas`, `/api/empresas/{id}` | Consultar empresas y completar NIT y representante legal | Administrador, coordinador |

**Preinscripción por enlace.** La persona llena el formulario sin cuenta y la administración lo revisa.

| Método | Ruta | Descripción | Acceso |
|---|---|---|---|
| GET | `/api/publico/cursos` | Cursos que reciben inscripciones | Público |
| GET | `/api/publico/autorizacion-datos` | Texto y versión de la autorización de datos personales | Público |
| POST | `/api/publico/preinscripciones` | Enviar la solicitud. Responde 204 sin datos, también si el documento ya estaba registrado; 429 si se pasa de 40 envíos por dirección IP en 15 minutos | Público |
| GET | `/api/preinscripciones?estado=&buscar=&pagina=&tamano=` | Solicitudes `PENDIENTE` (por defecto), `APROBADA` o `RECHAZADA` | Administrador, coordinador |
| POST | `/api/preinscripciones/{id}/aprobar` | `{ arl }` → crea la cuenta si hace falta, inscribe y llena la ficha. Los cursos de alturas exigen ARL nivel V | Administrador, coordinador |
| POST | `/api/preinscripciones/{id}/rechazar` | `{ motivo }` | Administrador, coordinador |

**Ficha de inscripción** (formatos ECM-HSQ-FR06 y FR016). Entran el dueño de la inscripción, el administrador y el coordinador; el instructor no.

| Método | Ruta | Descripción |
|---|---|---|
| GET, PUT | `/api/inscripciones/{id}/ficha` | Datos generales y lista de requisitos; nunca incluye datos de salud |
| PUT | `/api/inscripciones/{id}/ficha/requisitos` | Marcar documentos recibidos (solo administrador y coordinador) |
| POST | `/api/inscripciones/{id}/ficha/documentos/{requisito}` | Subir el archivo de un requisito (`multipart/form-data`, campo `archivo`): PDF, JPG o PNG de hasta 10 MB. Reemplaza el anterior. Si lo sube el personal, queda aprobado |
| GET, DELETE | `/api/inscripciones/{id}/ficha/documentos/{requisito}` | Descargar o borrar el archivo. El participante no puede borrar uno aprobado |
| PUT | `/api/inscripciones/{id}/ficha/documentos/{requisito}/revision` | `{ idDocumento, aprobado, motivo }`: aprobar o pedir corregirlo (solo administrador y coordinador). Responde 409 si el participante lo cambió |
| GET | `/api/documentos/pendientes?pagina=&tamano=` | Inscripciones con documentos por revisar (solo administrador y coordinador) |
| GET | `/api/autorizacion-salud` | Texto y versión de la autorización que se debe mostrar |
| GET, PUT | `/api/inscripciones/{id}/ficha/salud` | Datos de salud; exige `autoriza: true` y la versión vigente del texto. Si el personal transcribe un formato en papel, también `fechaFirma`. Corregir datos ya autorizados conserva la autorización original |
| PUT | `/api/inscripciones/{id}/ficha/salud/consumo` | Declaración del día: `alcohol` y `sustancias` en las últimas 24 horas (409 si el participante ya declaró consumo) |
| DELETE | `/api/inscripciones/{id}/ficha/salud` | Retirar la autorización: borra los datos de salud y conserva la ficha (409 si declaró consumo hace menos de 24 horas) |

Los certificados médicos son datos de salud: solo se pueden subir después de autorizar la sección Salud y se borran si el participante retira la autorización.

Los datos de salud y los documentos se guardan cifrados con AES-256-GCM. La llave se genera **una sola vez** con `openssl rand -base64 32` y se define en `SIGRE_SALUD_LLAVE`:

- Nunca va al repositorio ni en la misma copia de seguridad que la base de datos.
- Hay que guardarla en un lugar seguro: **si se pierde, los datos de salud y los documentos no se pueden recuperar**.
- La aplicación no arranca sin ella, ni con una distinta a la que cifró los datos guardados. Con datos de demostración es opcional y se usa una temporal, así que los datos de salud no se pueden leer después de reiniciar.

Ejemplo de cuerpo para crear o editar un curso:

```json
{
  "nombreCurso": "Trabajo en Alturas",
  "duracionHoras": 40,
  "fechaInicio": "2027-03-01T08:00:00",
  "fechaFin": "2027-03-05T17:00:00",
  "lugar": "Pista de entrenamiento E.C.M.",
  "cupoMaximo": 15,
  "idInstructor": 1,
  "programa": "ALTURAS"
}
```

`programa` (`ALTURAS` o `CONFINADOS`) define los requisitos de la ficha. Es opcional: al crear se deduce del nombre y queda vacío si el curso no es de ninguno de los dos.

Más ejemplos listos para ejecutar en `docs/peticiones.http`.

### Reglas de negocio implementadas

- **Crear/editar curso:** nombre, lugar, fechas, cupo e instructor obligatorios; la fecha de inicio debe ser posterior a la actual (HU-05); la de fin, posterior a la de inicio; el cupo, un entero positivo; y el instructor debe tener la **licencia SST vigente**.
- **Editar:** solo cursos programados que no han iniciado; el cupo no puede quedar por debajo de los inscritos actuales (HU-06).
- **Eliminar:** solo cursos que no han iniciado; se eliminan en cascada sus inscripciones, por la composición del diagrama de clases (HU-07).
- **Buscar:** filtros opcionales por nombre, lugar, rango de fechas y estado; cada resultado incluye el cupo disponible (HU-08).
- **Inscribirse:** solo usuarios activos con rol ASISTENTE; el curso debe estar programado y no haber iniciado; no se permite inscribirse dos veces (una inscripción cancelada se reactiva); y se verifica el aforo bajo **bloqueo pesimista** de la fila del curso (`PESSIMISTIC_WRITE`, equivalente a `SELECT ... FOR UPDATE`), de modo que las solicitudes simultáneas no superen el cupo (HU-09).
- **Preinscripción:** no ocupa cupo hasta que se aprueba. Si la persona ya tenía cuenta, se usa esa y no se le cambian los datos. Al revisarla se borran los datos de la ficha guardados en la solicitud. El formulario no pide datos de salud.
- **Cancelar inscripción:** solo hasta 24 horas antes del inicio; el cupo se libera (HU-10).
- **ARL (RF-01):** en los cursos de alturas, la ARL debe ser nivel V y cubrir todas las fechas del curso; si no, responde 422 con el motivo (nivel IV, cobertura vencida o sin ARL).
- **Aforo por pista (RF-02):** el cupo máximo es de 15 personas.
- **Asistencia con QR (RF-03):** solo mientras el curso está en curso y una sola vez por inscripción.
- **Declaración de consumo:** quien declara haber consumido alcohol o sustancias no se admite en la capacitación durante 24 horas. Declarar que no hubo consumo solo sirve para ese mismo día. El instructor no puede registrar la asistencia sin la declaración del día y recibe el mismo mensaje en los dos casos (409), sin saber el motivo. Si alguien declara consumo después de ingresar, se anula su asistencia de ese día, salvo que ya tenga notas. Solo la administración corrige una declaración de consumo o recibe a quien no usa la aplicación.
- **Evaluación:** notas de 0 a 10; nota definitiva = (teórica + práctica) / 2; aprueba con 7,0 o más; no se califica sin asistencia (422) ni dos veces (409).
- **Certificados:** número consecutivo `CERT-TSA-AAAA-000000`, vigencia de 18 meses (12 el reentrenamiento) y hash SHA-256 de los datos certificados. Si alguien cambia un dato en la base de datos, la verificación lo marca como alterado. El formato firmado es el mismo del frontend (`contenidoFirmado`).
- **Diplomas:** cada curso usa el diseño `ECM` o `AZUL`; se puede cambiar en cualquier momento y se aplica también a los diplomas ya emitidos. El NIT, las licencias y los demás datos de E.C.M. se definen por configuración (`sigre.diploma.nit`, `licencia`, `aprobacion`, `certificacion`, `representante`, `licencia-representante`, `correo`, `direccion`, `web`, `telefono`) y nunca se guardan en el repositorio. Para cargarlos desde un archivo externo: `SPRING_CONFIG_ADDITIONAL_LOCATION=file:/ruta/diploma.yml`. Lo que falte no se imprime.
- **Hora:** la aplicación usa siempre la hora de Colombia, aunque el servidor esté en otra zona.
- **Errores:** respuestas con formato `ProblemDetail` (RFC 7807), sin trazas internas del servidor.

### Alcance y trabajo posterior

Este módulo no incluye, por pertenecer a otros módulos del backlog: registro de cuentas y segundo factor (parte de HU-01 a HU-04), notificaciones por correo (HU-12 a HU-14), reportes PDF/Excel (HU-15, HU-16) ni la generación del PDF del diploma, que hace el frontend. La asistencia con QR, las notas y los certificados se agregaron en la versión 1.1.0. El inicio de sesión con JWT y el registro histórico de certificaciones se agregaron en la versión 1.2.0.

## 7. Estándares de codificación aplicados

| Elemento | Estándar | Ejemplo |
|---|---|---|
| Paquetes | Minúsculas, sin guiones bajos, organizados por módulo y por capa | `com.ecm.sigre.cursos.service` |
| Clases e interfaces | PascalCase, sustantivos; sufijo según su capa | `CursoEvento`, `InscripcionService`, `CursoEventoController` |
| Métodos | camelCase, empiezan con verbo | `inscribir`, `obtenerAforoDisponible`, `validarLicencia` |
| Variables y atributos | camelCase, nombres descriptivos | `cupoMaximo`, `fechaInicio` |
| Constantes | MAYUSCULAS_CON_GUION_BAJO | `HORAS_LIMITE_CANCELACION` |
| Enumeraciones | Tipo en PascalCase; valores en MAYUSCULAS | `EstadoInscripcion.PENDIENTE` |
| Tablas y columnas | snake_case, igual que el diccionario de datos | `curso_evento`, `cupo_maximo` |
| Rutas de la API | Minúsculas y sustantivos en plural | `/api/cursos` |
| Pruebas | Clase `NombreClasePrueba`; método que describe el comportamiento esperado | `inscribirDebeFallarCuandoElCursoAlcanzoSuAforoMaximo` |
| Commits | Convención `tipo: descripción` (feat, fix, test, docs, chore) | `feat: agrega control de aforo` |

**Comentarios:** todas las clases y métodos públicos tienen documentación Javadoc, y los pasos con lógica no evidente tienen comentarios en línea.
**Inyección de dependencias:** por constructor, con atributos `final` (no por campo).

## 8. Control de versiones (Git local y GitHub)

Se usa el flujo definido en el plan de trabajo: `main` (estable), `develop` (integración) y `feature/` (cada funcionalidad).

```bash
git init
git branch -M main
git add .gitignore pom.xml src/main/java/com/ecm/sigre/SigreApplication.java src/main/resources
git commit -m "chore: estructura inicial del proyecto Spring Boot"
git remote add origin https://github.com/oskarled/sigre-modulo-cursos.git
git push -u origin main

git switch -c develop
git push -u origin develop

git switch -c feature/cursos-inscripciones
git add src/main/java/com/ecm/sigre/usuarios src/main/java/com/ecm/sigre/common
git commit -m "feat: agrega entidades de usuarios y manejo global de excepciones"
git add src/main/java/com/ecm/sigre/cursos/model src/main/java/com/ecm/sigre/cursos/repository src/main/java/com/ecm/sigre/cursos/specification
git commit -m "feat: agrega entidades CursoEvento e Inscripcion y sus repositorios"
git add src/main/java/com/ecm/sigre/cursos/dto src/main/java/com/ecm/sigre/cursos/service
git commit -m "feat: agrega servicios con reglas de negocio y control de aforo"
git add src/main/java/com/ecm/sigre/cursos/controller src/main/java/com/ecm/sigre/config
git commit -m "feat: agrega controladores REST y carga de datos iniciales"
git add src/test
git commit -m "test: agrega pruebas de repositorios, servicios y controladores"
git add README.md docs
git commit -m "docs: agrega README, script SQL y ejemplos de peticiones"
git push -u origin feature/cursos-inscripciones
```

Después, en GitHub: abrir un Pull Request de `feature/cursos-inscripciones` hacia `develop`, fusionarlo y luego integrar `develop` en `main`.

## 9. Relación con la lista de chequeo (IE-GA7-220501096-AA3-EV01)

| Indicador | Dónde se cumple |
|---|---|
| Selecciona y aplica un framework para la codificación del proyecto | Spring Boot 3.2 (`pom.xml`, `SigreApplication`, controladores, servicios y repositorios) |
| Integra herramientas para almacenamiento de datos | MySQL y H2 con Spring Data JPA / Hibernate (`model`, `repository`, `application*.properties`, `docs/script_base_datos.sql`) |
| Utiliza un estándar de codificación definido y usa comentarios en el código | Sección 7 de este documento y Javadoc en todas las clases |
| Utiliza un estándar de codificación definido | Nombres de paquetes, clases, métodos, variables y constantes según la sección 7 |

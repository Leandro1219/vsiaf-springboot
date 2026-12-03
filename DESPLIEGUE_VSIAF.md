# VSIAF 3.2 · Despliegue para la defensa

Preparación local del 3 de diciembre de 2026. Las direcciones `<backend>` y `<frontend>` deben sustituirse por los nombres efectivamente asignados. Los dominios `api.vsiaf.test` y `web.vsiaf.test` pertenecen exclusivamente al ensayo en Windows.

## 1. Arquitectura y acceso

Render Web Service ejecuta el JAR de Java 21 en Docker. Render Static Site publica Angular con una URL HTTPS de API incorporada al compilar. Solo Spring conecta a PostgreSQL. Cada entorno tiene su base, origen CORS y cuenta web propios.

Spring Security verifica BCrypt y emite un Bearer opaco aleatorio de 256 bits. La cuenta web se aprovisiona mediante dos variables de entorno independientes de USUARIO.DBF. El token caduca a los 30 minutos desde su emisión, se revoca con logout y se pierde al reiniciar el servidor. Esta solución está diseñada para **una instancia**. Angular guarda la sesión en memoria. Recargar o abrir otra pestaña requiere autenticarse. El cliente envía la credencial solamente a su API. Un 401 de sesión lleva al login, un 403 conserva la sesión. Al desconectarse sin red se borra la sesión del navegador y el token del servidor termina por caducar.

Se permiten al rol DEFENSA los métodos concretos de Oficinas/Responsables, Grupos/Auxiliares, catálogos y alta, ficha, navegación y aprobación de Activos. El resto de operaciones queda denegado en Spring. La documentación, el login y la salud mínima son públicos. La configuración es sin sesión HTTP, cookies ni Basic. Al requerir una cabecera Bearer explícita, no se utiliza un token CSRF de cookie. CORS acepta los métodos de la pantalla y orígenes exactos. El usuario de auditoría DBF se configura en Spring. Para la defensa conviene usar `defensa` como usuario web y de auditoría.

## 2. Inventario de cambios

| Área | Archivos |
|---|---|
| Seguridad y API Spring | `build.gradle`, `config/SeguridadWeb.java`, `config/SesionesWeb.java`, `config/EntornoProduccion.java`, `config/GenerarHashWeb.java`, `config/CorsConfig.java`, `config/OpenApiConfig.java`, `config/DemoDataInitializer.java`, `controller/AuthController.java`, `controller/SaludController.java`, `controller/ActivoFijoController.java` |
| Configuración, datos e informe | `src/main/resources/application.properties`, `application-prod.properties` en ese mismo directorio, `compose.yaml`, `.env.example`, `.dockerignore`, `.gitignore`, `sql/defensa_datos_ficticios.sql`, `tools/exportar_dbf.py`, `AVANCE_VSIAF.md` y esta guía |
| Pruebas Spring | `controller/SeguridadProduccionTest.java` y configuración de MockMvc de `ActivosPostgresTest`, `GruposPostgresTest`, `OficinaAngularTest`, `ResponsablesPostgresTest`. Estas cuatro suites comprueban los contratos funcionales anteriores, incluidos algunos endpoints heredados. La suite de seguridad y la integración HTTP ejercitan por separado la cadena real de filtros. |
| Angular | `angular.json`, `package.json`, `.node-version`, `tools/build-render.mjs`, `src/demo.d.ts`, `src/app/core/config/api.config.ts`, `core/auth/auth.service.ts` y su spec, `core/interceptors/error.interceptor.ts`, spec del login, `.gitignore`, `.github/workflows/deploy.yml`, `README.md` |

Las rutas Java pertenecen a `com/sis414/sis_414_parcial`. La grilla, las ventanas, los recursos gráficos y las reglas contables conservan sus fuentes anteriores. El cambio del endpoint de contexto añade la descripción real de la entidad para la cabecera.

## 3. Ejecución local en Windows

Usar dos terminales. En la del backend, desde `casi final`, cargar las variables en el proceso actual. La base aprobada es `vsiaf_evaluacion`, entidad 143, unidad SIS. Usar la contraseña real de la instalación cuando PostgreSQL la requiera. Los permisos de autenticación de PostgreSQL en localhost son independientes de la autenticación web.

```powershell
$priv = (Resolve-Path '..\privado_pre_render_20261203_012019').Path
$env:VSIAF_WEB_USERNAME = 'local'
$env:VSIAF_WEB_PASSWORD_HASH = [IO.File]::ReadAllText("$priv\local.bcrypt").Trim()
$env:DB_URL = 'jdbc:postgresql://localhost:5432/vsiaf_evaluacion'
$env:DB_USERNAME = 'postgres'
$env:DB_PASSWORD = (Get-Credential -UserName 'postgres' -Message 'Credencial PostgreSQL local').GetNetworkCredential().Password
$env:VSIAF_ENTIDAD_CODIGO = '143'
$env:VSIAF_UNIDAD_CODIGO = 'SIS'
$env:VSIAF_USUARIO = 'admin'
$env:SPRING_JPA_HIBERNATE_DDL_AUTO = 'validate'
$env:SPRING_SQL_INIT_MODE = 'never'
$env:VSIAF_CORS_ALLOWED_ORIGINS = 'http://localhost:4200,http://127.0.0.1:4200'
.\gradlew.bat bootJar
java -jar build/libs/app.jar --server.port=8080 --server.address=127.0.0.1
```

El proceso local habitual puede estar ya escuchando en 8080. No lanzar uno duplicado. Para obtener la contraseña de la cuenta Windows de prueba local sin mostrarla en pantalla, desde la misma cuenta de Windows usar `(Import-Clixml "$priv\cuenta-local.clixml").GetNetworkCredential().Password | Set-Clipboard`, pegarla en el login como usuario `local` y limpiar el portapapeles al terminar. El archivo está protegido con DPAPI. Mantener fuera de Git tanto este material como la carpeta privada completa.

En la otra terminal, entrar en `vsiaf-frontend`, usar Node 24.22.3 y ejecutar `npm ci`, seguido de `npm start`. Abrir `http://localhost:4200`. Desarrollo usa su API local. `npm run build:local` genera una compilación de desarrollo. Compose sigue disponible para una instalación local independiente. Su contenedor PostgreSQL usa un volumen distinto de la instalación Windows y requiere su propio aprovisionamiento. Definir las variables de `.env.example` en un `.env` privado. En Compose usar comillas simples en el valor del hash BCrypt para conservar los signos de dólar.

## 4. Crear la credencial de producción

Desde una terminal interactiva con el JAR compilado y Java 21, ejecutar:

```powershell
java "-Dloader.main=com.sis414.sis_414_parcial.config.GenerarHashWeb" -cp build/libs/app.jar org.springframework.boot.loader.launch.PropertiesLauncher
```

Introducir una contraseña nueva y exclusiva para la defensa (mínimo 12 caracteres, máximo 72 bytes UTF-8). Entregarla al docente por un canal privado y guardar el hash generado en el secreto `VSIAF_WEB_PASSWORD_HASH` de Render. Se emplea BCrypt de coste 12. Cambiar el secreto y reiniciar invalida las sesiones anteriores. Nunca usar el hash o la contraseña del ensayo como credencial de Internet.

## 5. PostgreSQL remoto y restauración

**Archivo preparado:** `../privado_pre_render_20261203_012019/defensa-render.dump`, formato personalizado de PostgreSQL, 58.227 bytes. SHA-256 `721226af2267d26b0e9b7f62bef9a0fd341a56dec6769093560ad1ec6427505c`. La carpeta contiene además `trabajo-privado.dump`, respaldo completo de la base de trabajo que debe permanecer privado y local. Seleccionar por nombre y verificar el hash antes de restaurar.

La copia de defensa tiene la estructura completa, claves, secuencias e índices y la instancia institucional 143/SIS. Las filas de uso se sustituyeron por una oficina, un responsable con CI ficticio, un auxiliar y el activo elaborado DEFENSA01. Conserva los 39 grupos, 142 organismos, 10 expediciones, 3 estados y 12 meses. La tabla histórica de usuarios está vacía. Los datos de pruebas de integración posteriores pertenecen a otra base.

1. Crear una base **vacía y exclusiva** para la defensa, UTF-8. Preferir la misma versión mayor que la fuente (PostgreSQL 17) y la misma región que Spring. El respaldo se generó con herramientas cliente PostgreSQL 18 y se restauró sobre servidor 17.7. Utilizar `pg_restore` 18 o compatible con el formato del archivo. Para un proveedor distinto, seguir sus condiciones de TLS y certificados.
2. Desde Windows o una estación de administración autorizada, configurar `PGHOST`, `PGPORT`, `PGDATABASE`, `PGUSER` del **destino remoto**. Usar un archivo de contraseñas privado o el diálogo del cliente para el administrador temporal. Usar `PGSSLMODE=verify-full` y la CA adecuada para la conexión externa. Autorizar solo la IP necesaria para la restauración. Comprobar destino y vacío antes de escribir.
3. En PowerShell, con las utilidades PostgreSQL en PATH y el directorio del backend como punto de partida:

```powershell
$archivo = '..\privado_pre_render_20261203_012019\defensa-render.dump'
Get-FileHash -Algorithm SHA256 $archivo
psql -X -c 'select current_database(),current_user,inet_server_addr(),version()'
psql -X -c "select tablename from pg_tables where schemaname='public'"
pg_restore --list $archivo
pg_restore --single-transaction --exit-on-error --no-owner --no-acl -d $env:PGDATABASE $archivo
```

4. Verificar recuentos, claves, secuencias y relaciones. En un destino recién restaurado, `select count(*) from usuario` debe devolver 0 y `select codigo,api_estado from activo_fijo` debe mostrar DEFENSA01 con estado 0. Comprobar `pg_indexes` para `uq_auxiliar_unidad_grupo_codigo` y `uq_activo_unidad_codigo_fox`. Conceder al rol de aplicación acceso al esquema, las tablas y las secuencias necesarias (USAGE de esquema, SELECT/INSERT/UPDATE/DELETE según la funcionalidad, USAGE/SELECT de secuencias). Reservar DDL y propiedad de los objetos para el rol de mantenimiento. Restringir el acceso externo a la base tras la restauración.
5. El ZIP de DBF/FPT sirve para comparar con el original. Para regenerarlo con Spring protegido, obtener un token mediante login, cargarlo como `VSIAF_API_TOKEN` solo en el proceso del exportador y configurar `VSIAF_API_URL` y PostgreSQL **del mismo entorno**. Usar HTTPS para la API remota. El procedimiento y los demás argumentos están en `MATRIZ_DBF.md` y `AVANCE_VSIAF.md`.

### SQL y orden

Una **restauración integral del dump de defensa ya incluye estructura, índices y catálogos**. En ese caso no ejecutar ningún script de carga adicional. Para reproducir en una base local nueva la preparación realizada, restaurar el esquema obtenido con `pg_dump --schema-only`, importar exclusivamente las diez filas verificadas de `cla_depts` con su secuencia y ejecutar con `psql -X -v ON_ERROR_STOP=1 -f sql/defensa_datos_ficticios.sql`. El script exige una base nueva con prefijo `vsiaf_defensa_` y llama a 06, 07 y 09 en orden.

| Script | Uso |
|---|---|
| 01 y 05 | Diagnóstico histórico de Oficinas y duplicados. |
| 02, 03 y 04 | Trabajos opcionales para esquemas heredados o datos de prueba. Requieren revisión del caso concreto. |
| 06 | Catálogo de grupos y clave funcional de auxiliares. |
| 07 | Estados, financiadores e índice de activos. |
| 09 | Meses, atributos históricos faltantes de 143 e índice de código normalizado. |
| 08 | Vistas temporales de la sesión del exportador. |

## 6. Publicación futura de los repositorios

El backend conserva `Leandro1219/vsiaf-springboot`. El frontend conserva el historial del docente en `upstream` con URL de push deshabilitada. Su `origin` local apunta al futuro `Leandro1219/vsiaf-frontend`. El workflow de Pages se convirtió en una comprobación manual sin despliegue. No se creó ningún repositorio remoto durante la preparación.

**Pendiente antes de publicar:** acreditar permiso de redistribución del código base y los iconos, imágenes y logotipos originales. La atribución está en el README. En los proyectos y referencias locales revisados no se acreditó una licencia que autorice esa publicación. El historial del frontend conserva la antigua credencial de demo codificada. Ya no funciona en el nuevo sistema. El backend contiene ejemplos históricos identificados por patrones de CI. Revisarlos antes de hacer público el historial. No se reescribió ningún commit. Un repositorio privado permite limitar el acceso al código, pero la exhibición de los gráficos en el sitio también requiere revisar el permiso correspondiente.

Una vez resueltos permisos y revisión, crear en la cuenta propia un **repositorio vacío** llamado `vsiaf-frontend`, sin inicializar README ni licencia. En cada directorio por separado, revisar los archivos locales. Incluir los módulos Angular, sus recursos requeridos, clases y tests Java, scripts SQL, wrapper y `src/main/resources/ufv-vsiaf.csv`. Excluir capturas personales, dumps, secretos, originales, partes privadas de informes y configuraciones del equipo. Usar rutas concretas para agregar después de la revisión.

```powershell
git remote -v
git status --short --untracked-files=all
# Agregar solo las rutas revisadas con git add -- ruta1 ruta2 ...
git diff --cached --stat
git diff --cached --check
git diff --cached
git commit -m "Preparar VSIAF para el despliegue de defensa"
git push -u origin main
```

Para preparar el índice tras revisar el contenido, desde el backend se puede usar `git add -- src gradle gradlew gradlew.bat build.gradle settings.gradle Dockerfile compose.yaml .dockerignore .gitignore .env.example sql tools README.md DESPLIEGUE_VSIAF.md INDICES_VSIAF.md MATRIZ_DBF.md`. Desde el frontend, usar `git add -- src public tools .github/workflows/deploy.yml .gitignore .node-version angular.json package.json package-lock.json tsconfig*.json README.md`. Revisar por separado el informe histórico AVANCE_VSIAF.md y cualquier guía con referencias a datos de trabajo antes de decidir si corresponde distribuirla.

Aplicar los comandos independientemente a ambos repositorios. Si Git detecta cambios remotos nuevos, revisar antes de integrar. No forzar el envío. Los comandos de publicación quedan a cargo del equipo.

## 7. Configuración exacta de Render

**Web Service:** conectar el backend, rama `main`, raíz del repositorio, lenguaje Docker, Dockerfile `./Dockerfile`, contexto `.`, comando de inicio de la imagen sin override, una instancia y health check `/health`. Usar despliegue manual para la primera puesta en marcha. El Dockerfile construye con Temurin 21 JDK Alpine y Wrapper Gradle, copia `app.jar` a Temurin 21 JRE Alpine y ejecuta `java -jar app.jar`. La aplicación escucha en `0.0.0.0` y lee el puerto de Render.

| Variable del Web Service | Valor o finalidad |
|---|---|
| SPRING_PROFILES_ACTIVE | `prod`. Hibernate valida el esquema, la inicialización SQL está desactivada. |
| DB_URL | `jdbc:postgresql://<host-interno>:<puerto>/<base>` con las opciones TLS correspondientes. Usar JDBC, y no incluir usuario ni contraseña en la URL. Para conexiones externas usar verificación de identidad del servidor. |
| DB_USERNAME / DB_PASSWORD | Credenciales remotas del rol de aplicación en el entorno privado del servicio. |
| VSIAF_ENTIDAD_CODIGO / VSIAF_UNIDAD_CODIGO | `143` y `SIS`. Se resuelven en el backend. |
| VSIAF_USUARIO | `defensa`, código de auditoría de hasta ocho caracteres. |
| VSIAF_WEB_USERNAME / VSIAF_WEB_PASSWORD_HASH | Cuenta web `defensa` y hash BCrypt secreto generado para Internet. Conservar los signos de dólar literalmente en el panel. |
| VSIAF_CORS_ALLOWED_ORIGINS | `https://<frontend>.onrender.com`, origen exacto, sin slash final ni ruta. |
| PORT | Suministrado por Render. El perfil de producción lo requiere. |

**Static Site:** conectar el repositorio propio del frontend, rama `main`, raíz del repositorio. Configurar `NODE_VERSION=24.22.3` y `VSIAF_API_URL=https://<backend>.onrender.com/api`. Esta última variable es pública. Comando de compilación `npm ci && npm run build:render`. Directorio publicado `dist/vSIAF_FE/browser`. Añadir la regla **Rewrite** con fuente `/*` y destino `/index.html`. Mantener `base href="/"`. Una modificación de la URL pública requiere volver a compilar Angular. Las contraseñas y tokens nunca se configuran en el sitio estático.

Reservar o identificar ambos nombres de servicio antes de fijar CORS y la URL pública. Primero restaurar la base, después arrancar Spring y comprobar salud/Swagger, y finalmente construir Angular con el nombre HTTPS real. Si cambia el dominio, actualizar las dos referencias.

## 8. Verificación de la defensa

- Abrir `https://<backend>.onrender.com/health`, `/swagger-ui/index.html` y `/v3/api-docs`. En Swagger ejecutar `POST /api/auth/login` con los campos `usuario` y `psw`. Copiar solo el campo token en **Authorize → Sesion**, sin prefijo Bearer. Probar un GET de negocio, luego logout y verificar que el mismo token devuelve 401. Una cuenta válida debe obtener 403 para administración. Swagger usa el servidor relativo `/` y hereda HTTPS del navegador.
- Desde una computadora distinta abrir Angular, iniciar sesión, comprobar cabecera 143/SIS, catálogos, Oficinas, Grupos y Activos. Probar Nuevo, Guardar y Aprobar con datos ficticios, consultar de nuevo después de reiniciar, recargar una ruta interna y verificar login. Revisar OPTIONS y que todas las solicitudes vayan al backend público por HTTPS.
- Arranque Linux, memoria máxima, CPU, tiempo de despertar tras reposo, lectura UFV desde el JAR dentro del contenedor y comportamiento bajo los límites de Free **quedan para Render por decisión del equipo**. Medir en el panel durante arranque, primera generación de Swagger y recorrido concurrente. Conservar margen para memoria nativa además del heap. No se cambió la memoria JVM ni el tamaño del pool sin medidas Linux.
- Si se contrata en el futuro Render Postgres Free, tener en cuenta su caducidad a los 30 días y la ausencia de respaldos gestionados. El Web Service Free puede entrar en reposo. Conservar el dump privado y probar restauración antes de la evaluación. [Condiciones de Free](https://render.com/docs/free) · [Docker](https://render.com/docs/docker) · [PostgreSQL](https://render.com/docs/postgresql-creating-connecting) · [Reescrituras](https://render.com/docs/redirects-rewrites)

## 9. Resultados de la preparación

- 49 pruebas Spring, incluidas las 46 anteriores, sin fallos ni omisiones. Se activaron `VSIAF_TEST_POSTGRES=1` y `VSIAF_TEST_CONCURRENCIA=1` únicamente en la base de ensayo. Se añadieron login, contexto, permisos, revocación, caducidad, Swagger, salud y CORS.
- 6 pruebas Angular, incluidas las 4 anteriores. Se verificaron el contrato de login, el destino de la cabecera Bearer, los estados 401/403 y logout. Build de producción con Node 24.22.3. Se rechazaron variable ausente y URL HTTP, y se comprobó la URL HTTPS en el JavaScript entregado.
- Chrome ejecutó el bundle de producción con frontend y API en **dos orígenes HTTPS locales distintos**, un proxy de ensayo y PostgreSQL restaurado. Se comprobaron login correcto e incorrecto, contexto, catálogos y navegación. Guardar un activo devolvió 201 y aprobarlo devolvió 200, con valor neto 599,795.12. La inactivación de su responsable quedó bloqueada. Se probaron Deshacer en Grupos y el retorno al login.
- La copia de defensa se restauró con pg_restore. Se verificaron nuevas altas y persistencia, exportación autenticada de 12 DBF/5 FPT y los 33 campos de ACTUAL. El JAR incluye el perfil prod y `BOOT-INF/classes/ufv-vsiaf.csv` de 89.826 bytes.
- El catálogo UFV conserva 4.727 fechas hasta el **31/12/2026**. No se interpolan las 31 fechas discrepantes ni la duplicada. Aprobación conserva las restricciones del día de incorporación, año no bisiesto, grupo, vida e historial. Para la demostración cuidar la fecha efectiva de aprobación si se supera la cobertura. Véanse `INDICES_VSIAF.md` y `AVANCE_VSIAF.md`.

La cuenta web y el hash de producción deben crearse para la instalación real. Los dominios, accesos de GitHub, permisos de redistribución y el ensayo de recursos Linux requieren confirmación antes de dar por publicado el servicio.

### Cierre del ensayo en Windows

La cuenta local accedió desde Chrome en 4200 al servicio de trabajo en 8080 y consultó Activos bajo 143/SIS. Recargar la ruta protegida volvió al login. Swagger UI envió un GET autenticado de contexto a la API HTTPS detrás del proxy y recibió 200. El perfil prod sin DB_URL rechazó el arranque y el controlador JDBC identificó la variable sin resolver.

Para comprobar el tiempo de vida por HTTP se inició el JAR con un puerto adicional y vigencia temporal de cinco segundos. La consulta respondió 401 sin token, 200 con token válido y 401 al caducar. Administración respondió 403. Logout devolvió 204 y la siguiente consulta con esa credencial devolvió 401. El entorno ordinario usa 30 minutos. Entre dos arranques independientes del servidor de ensayo, la ficha conservó el estado APROBADO y el valor neto 599,795.12.

Se cerraron el navegador temporal, el proxy TLS y los JAR de ensayo (61583–61586). Se retiraron el perfil de Chrome, los secretos desechables y la base de regresión. La entrega conserva la base limpia `vsiaf_defensa_render_20261203`, su volcado verificado y el entorno Windows de trabajo. Para repetir pruebas con escritura, restaurar el volcado en **otra base vacía**. Los datos y secuencias de trabajo se compararon con el respaldo privado. Los 48 conjuntos comparados coincidieron.

En Git se comprobaron la exclusión efectiva de las carpetas de capturas, volcados, originales y formatos de credenciales, y la inclusión de los recursos de compilación. La inspección por patrones de las rutas candidatas abarcó 223 archivos de texto en el backend y 72 en el frontend, sin detectar claves privadas, hashes BCrypt completos, credenciales de conexión embebidas ni tokens con los formatos buscados. El historial conserva las excepciones mencionadas en el apartado 6.

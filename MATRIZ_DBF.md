# Correspondencia entre FoxPro y PostgreSQL

Las columnas se presentan en el orden físico del DBF. Las expresiones SQL y sus alias se resuelven en 08_vistas_dbf.sql. El exportador comprueba ancho, escala, codificación y fechas antes de crear el directorio final. N conserva decimales; C conserva ceros iniciales; L usa T/F o desconocido; M guarda texto en FPT y D usa AAAAMMDD. PostgreSQL NULL se representa vacío; NULL y texto vacío pueden ser indistinguibles en FoxPro. Los códigos se reconstruyen por FK en el contexto y no son PK PostgreSQL. Para ACTUAL.API_ESTADO la vista traduce 0/1 interno a 1/3 original: el código de alta del formulario FoxPro asigna 1, el clic de Aprobar asigna 3 y el texto de consulta interpreta 3 como APROBADO. La vista conserva cualquier otro estado histórico. El exportador detiene la entrega si encuentra uno pendiente de identificar. No se migran filas de trabajo. Las etiquetas de página de códigos de las plantillas son 0x03 (1252) y 0x02 (850). El catálogo de grupos contiene anomalías OEM históricas: la exportación codifica el texto normalizado de PostgreSQL según la cabecera.

## Origen y validación en los formularios

- El servidor resuelve ENTIDAD y UNIDAD desde el contexto. CODOFIC, CODRESP y CODAUX se asignan al crear, dentro del ámbito correspondiente. CODCONT identifica el catálogo original. Las columnas que terminan en Id en las peticiones se resuelven mediante las relaciones indicadas en la matriz.
- NOMAUX es obligatorio y admite 50 caracteres. Modificar una fila conserva código, grupo u oficina, estado y el memo que la grilla no edita. Las fechas y usuarios de escritura provienen del servidor.
- ACTUAL recibe del formulario CODIGO y DESCRIP obligatorios, fecha de calendario válida y costo decimal estrictamente positivo de hasta doce enteros y dos decimales. Se exige un código de activo por unidad. La vida útil inicial viene del grupo. El auxiliar debe pertenecer al grupo y unidad, y el responsable a la oficina. Para una adquisición nueva ambos asignados, oficina y responsable, deben estar activos. El estado físico procede de ESTADO.
- CODIGOSEC, OBSERV, COD_RUBE, ORG_FIN y NRO_CONV son opcionales. La UFV de pantalla, el factor, la depreciación calculada y el neto se obtienen por fecha y no ocupan columnas nuevas en ACTUAL.DBF. DEPACU conserva la depreciación inicial almacenada. DIA_ANT, MES_ANT, ANO_ANT, VUT_ANT, COSTO_ANT, B_REV, BAND_UFV y BANDERAS se exportan tal como están en la entidad. Un alta ordinaria no pide esos campos históricos.
- En una comparación contable, usar la misma entidad, unidad, clave funcional y fecha de cálculo. Conservar los FPT junto a los DBF. Las claves de relación y la traducción de estados se describen en las filas correspondientes.

## OFICINA

Modelo Oficina.

| Campo | Tipo | Ancho | Escala | Offset | Java / relación | Origen SQL | Regla |
|---|---|---:|---:|---:|---|---|---|
| ENTIDAD | C | 4 | 0 | 1 | oficina.entidadCodigo / unidad.entidad.codigo | `coalesce(o.entidad,e.codigo)` | Texto representable y longitud en bytes |
| UNIDAD | C | 5 | 0 | 5 | oficina.unidadCodigo / unidad.unidad | `coalesce(o.unidad,u.unidad)` | Texto representable y longitud en bytes |
| CODOFIC | N | 4 | 0 | 10 | codOfic | `o.cod_ofic` | Decimal exacto y ancho físico |
| NOMOFIC | C | 65 | 0 | 14 | nomOfic | `o.nom_ofic` | Texto representable y longitud en bytes |
| OBSERV | M | 10 | 0 | 79 | observ | `o.observ` | Texto en archivo memo |
| FEULT | D | 8 | 0 | 89 | feult | `o.feult` | Fecha de calendario o vacía |
| USUAR | C | 8 | 0 | 97 | usuar | `o.usuar` | Texto representable y longitud en bytes |
| API_ESTADO | N | 1 | 0 | 105 | apiEstado | `o.api_estado` | Decimal exacto y ancho físico |

## RESP

Modelo Responsable.

| Campo | Tipo | Ancho | Escala | Offset | Java / relación | Origen SQL | Regla |
|---|---|---:|---:|---:|---|---|---|
| ENTIDAD | C | 4 | 0 | 1 | oficina.entidadCodigo / unidad.entidad.codigo | `coalesce(o.entidad,e.codigo)` | Texto representable y longitud en bytes |
| UNIDAD | C | 5 | 0 | 5 | oficina.unidadCodigo / unidad.unidad | `coalesce(o.unidad,u.unidad)` | Texto representable y longitud en bytes |
| CODOFIC | N | 4 | 0 | 10 | oficina.codOfic | `o.cod_ofic` | Decimal exacto y ancho físico |
| CODRESP | N | 5 | 0 | 14 | codResp | `r.cod_resp` | Decimal exacto y ancho físico |
| NOMRESP | C | 35 | 0 | 19 | nomResp | `r.nom_resp` | Texto representable y longitud en bytes |
| CARGO | C | 35 | 0 | 54 | cargo | `r.cargo` | Texto representable y longitud en bytes |
| OBSERV | M | 10 | 0 | 89 | observ | `r.observ` | Texto en archivo memo |
| CI | C | 20 | 0 | 99 | ci | `r.ci` | Texto con ceros iniciales. En alta y edición, de 6 a 20 dígitos. Se permiten repeticiones. |
| FEULT | D | 8 | 0 | 119 | feult | `r.feult` | Fecha de calendario o vacía |
| USUAR | C | 8 | 0 | 127 | usuar | `r.usuar` | Texto representable y longitud en bytes |
| COD_EXP | N | 2 | 0 | 135 | departamentoExp.codigo | `d.codigo` | Decimal exacto y ancho físico |
| API_ESTADO | N | 1 | 0 | 137 | apiEstado | `r.api_estado` | Decimal exacto y ancho físico |

## CODCONT

Modelo Grupo.

| Campo | Tipo | Ancho | Escala | Offset | Java / relación | Origen SQL | Regla |
|---|---|---:|---:|---:|---|---|---|
| CODCONT | N | 2 | 0 | 1 | codCont | `g.cod_cont` | Decimal exacto y ancho físico |
| NOMBRE | C | 50 | 0 | 3 | nombre | `g.nombre` | Texto representable y longitud en bytes |
| VIDAUTIL | N | 4 | 0 | 53 | vidaUtil | `g.vida_util` | Decimal exacto y ancho físico |
| OBSERV | M | 10 | 0 | 57 | observ | `g.observ` | Texto en archivo memo |
| DEPRECIAR | L | 1 | 0 | 67 | depreciar | `g.depreciar` | Lógico o desconocido |
| ACTUALIZAR | L | 1 | 0 | 68 | actualizar | `g.actualizar` | Lógico o desconocido |
| FEULT | D | 8 | 0 | 69 | feult | `g.feult` | Fecha de calendario o vacía |
| USUAR | C | 8 | 0 | 77 | usuar | `g.usuar` | Texto representable y longitud en bytes |

## AUXILIAR

Modelo Auxiliar.

| Campo | Tipo | Ancho | Escala | Offset | Java / relación | Origen SQL | Regla |
|---|---|---:|---:|---:|---|---|---|
| ENTIDAD | C | 4 | 0 | 1 | unidad.entidad.codigo | `e.codigo` | Texto representable y longitud en bytes |
| UNIDAD | C | 5 | 0 | 5 | unidad.unidad | `u.unidad` | Texto representable y longitud en bytes |
| CODCONT | N | 2 | 0 | 10 | grupo.codCont | `g.cod_cont` | Decimal exacto y ancho físico |
| CODAUX | N | 3 | 0 | 12 | codAux | `a.cod_aux` | Decimal exacto y ancho físico |
| NOMAUX | C | 50 | 0 | 15 | nomAux | `a.nom_aux` | Texto representable y longitud en bytes |
| OBSERV | M | 10 | 0 | 65 | observ | `a.observ` | Texto en archivo memo |
| FEULT | D | 8 | 0 | 75 | feult | `a.feult` | Fecha de calendario o vacía |
| USUAR | C | 8 | 0 | 83 | usuar | `a.usuar` | Texto representable y longitud en bytes |

## ACTUAL

Modelo ActivoFijo.

| Campo | Tipo | Ancho | Escala | Offset | Java / relación | Origen SQL | Regla |
|---|---|---:|---:|---:|---|---|---|
| UNIDAD | C | 5 | 0 | 1 | unidad.unidad | `u.unidad` | Texto representable y longitud en bytes |
| ENTIDAD | C | 4 | 0 | 6 | unidad.entidad.codigo | `e.codigo` | Texto representable y longitud en bytes |
| CODIGO | C | 15 | 0 | 10 | codigo | `a.codigo` | Texto representable y longitud en bytes |
| CODCONT | N | 2 | 0 | 25 | grupo.codCont | `g.cod_cont` | Decimal exacto y ancho físico |
| CODAUX | N | 3 | 0 | 27 | auxiliar.codAux | `x.cod_aux` | Decimal exacto y ancho físico |
| VIDAUTIL | N | 6 | 2 | 30 | vidaUtil | `a.vida_util` | Decimal exacto y ancho físico |
| DESCRIP | C | 150 | 0 | 36 | descrip | `a.descrip` | Texto representable y longitud en bytes |
| COSTO | N | 15 | 2 | 186 | costo | `a.costo` | Decimal exacto y ancho físico |
| DEPACU | N | 15 | 2 | 201 | depacu | `a.depacu` | Decimal exacto y ancho físico |
| MES | N | 2 | 0 | 216 | mes | `a.mes` | Decimal exacto y ancho físico |
| ANO | N | 4 | 0 | 218 | ano | `a.ano` | Decimal exacto y ancho físico |
| B_REV | L | 1 | 0 | 222 | brev | `a.brev` | Lógico o desconocido |
| DIA | N | 2 | 0 | 223 | dia | `a.dia` | Decimal exacto y ancho físico |
| CODOFIC | N | 4 | 0 | 225 | oficina.codOfic | `o.cod_ofic` | Decimal exacto y ancho físico |
| CODRESP | N | 5 | 0 | 229 | responsable.codResp | `r.cod_resp` | Decimal exacto y ancho físico |
| OBSERV | M | 10 | 0 | 234 | observ | `a.observ` | Texto en archivo memo |
| DIA_ANT | N | 2 | 0 | 244 | diaAnt | `a.dia_ant` | Decimal exacto y ancho físico |
| MES_ANT | N | 2 | 0 | 246 | mesAnt | `a.mes_ant` | Decimal exacto y ancho físico |
| ANO_ANT | N | 4 | 0 | 248 | anoAnt | `a.ano_ant` | Decimal exacto y ancho físico |
| VUT_ANT | N | 3 | 0 | 252 | vutAnt | `a.vut_ant` | Decimal exacto y ancho físico |
| COSTO_ANT | N | 15 | 2 | 255 | costoAnt | `a.costo_ant` | Decimal exacto y ancho físico |
| BAND_UFV | L | 1 | 0 | 270 | bandUfv | `a.band_ufv` | Lógico o desconocido |
| CODESTADO | N | 2 | 0 | 271 | estado.codEstado | `s.cod_estado` | Decimal exacto y ancho físico |
| COD_RUBE | C | 15 | 0 | 273 | codRube | `a.cod_rube` | Texto representable y longitud en bytes |
| NRO_CONV | C | 10 | 0 | 288 | nroConv | `a.nro_conv` | Texto representable y longitud en bytes |
| ORG_FIN | C | 3 | 0 | 298 | organismoFin.codigo | `f.codigo` | Texto representable y longitud en bytes |
| FEULT | D | 8 | 0 | 301 | feult | `a.feult` | Fecha de calendario o vacía |
| USUAR | C | 8 | 0 | 309 | usuar | `a.usuar` | Texto representable y longitud en bytes |
| API_ESTADO | N | 1 | 0 | 317 | apiEstado | `a.api_estado` | Elaborado 0 → 1, aprobado 1 → 3 |
| CODIGOSEC | C | 15 | 0 | 318 | codigoSec | `a.codigo_sec` | Texto representable y longitud en bytes |
| BANDERAS | C | 12 | 0 | 333 | banderas | `a.banderas` | Texto representable y longitud en bytes |
| FEC_MOD | D | 8 | 0 | 345 | fecMod | `a.fec_mod` | Fecha de calendario o vacía |
| USU_MOD | C | 8 | 0 | 353 | usuMod | `a.usu_mod` | Texto representable y longitud en bytes |

## ESTADO

Modelo Estado.

| Campo | Tipo | Ancho | Escala | Offset | Java / relación | Origen SQL | Regla |
|---|---|---:|---:|---:|---|---|---|
| CODESTADO | N | 2 | 0 | 1 | codEstado | `s.cod_estado` | Decimal exacto y ancho físico |
| NOMESTADO | C | 10 | 0 | 3 | nomEstado | `s.nom_estado` | Texto representable y longitud en bytes |

## ORGANISMO_FIN

Modelo OrganismoFin.

| Campo | Tipo | Ancho | Escala | Offset | Java / relación | Origen SQL | Regla |
|---|---|---:|---:|---:|---|---|---|
| GESTION | N | 4 | 0 | 1 | gestion | `f.gestion` | Decimal exacto y ancho físico |
| OF | C | 3 | 0 | 5 | codigo | `f.codigo` | Texto representable y longitud en bytes |
| DES | C | 100 | 0 | 8 | descripcion | `f.descripcion` | Texto representable y longitud en bytes |
| SIGLA | C | 15 | 0 | 108 | sigla | `f.sigla` | Texto representable y longitud en bytes |

## CLA_DEPTS

Modelo Departamento.

| Campo | Tipo | Ancho | Escala | Offset | Java / relación | Origen SQL | Regla |
|---|---|---:|---:|---:|---|---|---|
| CODIGO | N | 2 | 0 | 1 | codigo | `d.codigo` | Decimal exacto y ancho físico |
| DESC | C | 15 | 0 | 3 | descripcion | `upper(d.descripcion)` | Texto representable y longitud en bytes |
| SIGLA | C | 10 | 0 | 18 | sigla | `d.sigla` | Texto representable y longitud en bytes |

## MES

Modelo Mes.

| Campo | Tipo | Ancho | Escala | Offset | Java / relación | Origen SQL | Regla |
|---|---|---:|---:|---:|---|---|---|
| MES | N | 2 | 0 | 1 | mes | `m.mes` | Decimal exacto y ancho físico |
| NOMMES | C | 10 | 0 | 3 | nomMes | `m.nom_mes` | Texto representable y longitud en bytes |

## UNIDADADMIN

Modelo UnidadAdmin.

| Campo | Tipo | Ancho | Escala | Offset | Java / relación | Origen SQL | Regla |
|---|---|---:|---:|---:|---|---|---|
| ENTIDAD | C | 4 | 0 | 1 | entidad.codigo | `e.codigo` | Texto representable y longitud en bytes |
| UNIDAD | C | 5 | 0 | 5 | unidad | `u.unidad` | Texto representable y longitud en bytes |
| DESCRIP | C | 120 | 0 | 10 | descrip | `u.descrip` | Texto representable y longitud en bytes |
| CIUDAD | C | 20 | 0 | 130 | ciudad | `u.ciudad` | Texto representable y longitud en bytes |
| ESTADOUNI | N | 1 | 0 | 150 | estadoUni | `u.estado_uni` | Decimal exacto y ancho físico |

## ENTIDADES

Modelo Entidad.

| Campo | Tipo | Ancho | Escala | Offset | Java / relación | Origen SQL | Regla |
|---|---|---:|---:|---:|---|---|---|
| GESTION | N | 4 | 0 | 1 | gestion | `e.gestion` | Decimal exacto y ancho físico |
| ENTIDAD | C | 4 | 0 | 5 | codigo | `e.codigo` | Texto representable y longitud en bytes |
| DESC_ENT | C | 110 | 0 | 9 | descEnt | `e.desc_ent` | Texto representable y longitud en bytes |
| SIGLA_ENT | C | 15 | 0 | 119 | siglaEnt | `e.sigla_ent` | Texto representable y longitud en bytes |
| SECTOR_ENT | N | 1 | 0 | 134 | sectorEnt | `e.sector_ent` | Decimal exacto y ancho físico |
| SUBSEC_ENT | N | 1 | 0 | 135 | subsecEnt | `e.subsec_ent` | Decimal exacto y ancho físico |
| AREA_ENT | N | 1 | 0 | 136 | areaEnt | `e.area_ent` | Decimal exacto y ancho físico |
| SUBAREAENT | N | 1 | 0 | 137 | subareaEnt | `e.subarea_ent` | Decimal exacto y ancho físico |
| NIVEL_INST | N | 1 | 0 | 138 | nivelInst | `e.nivel_inst` | Decimal exacto y ancho físico |

## CONFIG

Proyección del contexto efectivo de Spring y de las relaciones institucionales.

| Campo | Tipo | Ancho | Escala | Offset | Java / relación | Origen SQL | Regla |
|---|---|---:|---:|---:|---|---|---|
| ENTIDAD | C | 4 | 0 | 1 | unidad.entidad.codigo | `e.codigo` | Texto representable y longitud en bytes |
| DESCENT | C | 120 | 0 | 5 | unidad.entidad.descEnt | `e.desc_ent` | Texto representable y longitud en bytes |
| UNIDAD | C | 5 | 0 | 125 | unidad.unidad | `u.unidad` | Texto representable y longitud en bytes |
| DESCUNI | C | 120 | 0 | 130 | unidad.descrip | `u.descrip` | Texto representable y longitud en bytes |
| USUARIO | C | 10 | 0 | 250 | OficinaContextService.usuarioPrueba() | `current_setting('vsiaf.usuario')` | Texto representable y longitud en bytes |

## Segunda etapa · detalle de exportación

El offset es el desplazamiento en bytes desde el comienzo del registro. El byte cero es la marca de borrado. Se contrastó cada desplazamiento acumulado con el descriptor original y el lector independiente. AUXILIAR usa CP850. Las demás tablas usan CP1252. Los validadores de entidad comprueban los campos escalares antes de insertar o actualizar. Las claves foráneas aportan los códigos funcionales al exportar.

Las nuevas altas ordinarias guardan DEPACU=0.00, B_REV=.F., BAND_UFV=.F. y BANDERAS='0'. FEULT y USUAR proceden del servidor. Los campos anteriores y los de modificación inicial permanecen vacíos hasta la operación correspondiente. El respaldo anterior a la reparación conserva los tres ejemplos de estas banderas. MES reproduce la capitalización del DBF. CLA_DEPTS exporta las descripciones en mayúsculas; la pantalla conserva el catálogo aprobado. CONFIG proyecta ENTIDAD, UNIDAD y USUARIO del contexto efectivo publicado por Spring y las descripciones de las relaciones institucionales. La tabla local config no necesita una segunda fila de configuración. ENTIDADES conserva el ID de 143 y añade solamente datos históricos que faltaban (catálogo 2015).

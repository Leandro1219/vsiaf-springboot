-- Origen: CODCONT.DBF y CODCONT.FPT. Sin filas marcadas como eliminadas.
BEGIN;
LOCK TABLE grupo IN SHARE ROW EXCLUSIVE MODE;
INSERT INTO grupo (cod_cont, nombre, vida_util, depreciar, actualizar, observ, feult, usuar)
SELECT c.* FROM (VALUES
    (1, 'EDIFICACIONES', 40, true, true, NULL, NULL::date, NULL),
    (2, 'MUEBLES Y ENSERES DE OFICINA', 10, true, true, NULL, NULL::date, NULL),
    (3, 'MAQUINARIA EN GENERAL', 8, true, true, NULL, NULL::date, NULL),
    (4, 'EQUIPO MEDICO Y DE LABORATORIO', 8, true, true, NULL, NULL::date, NULL),
    (5, 'EQUIPO DE COMUNICACIONES', 8, true, true, NULL, NULL::date, NULL),
    (6, 'EQUIPO EDUCACIONAL Y RECREATIVO', 8, true, true, NULL, NULL::date, NULL),
    (7, 'BARCOS Y LANCHAS EN GENERAL', 10, true, true, NULL, NULL::date, NULL),
    (8, 'VEHICULOS AUTOMOTORES', 5, true, true, NULL, NULL::date, NULL),
    (9, 'AVIONES', 5, true, true, NULL, NULL::date, NULL),
    (10, 'MAQUINARIA PARA LA CONSTRUCCION', 5, true, true, NULL, NULL::date, NULL),
    (11, 'MAQUINARIA AGRICOLA', 4, true, true, NULL, NULL::date, NULL),
    (12, 'ANIMALES DE TRABAJO', 4, true, true, NULL, NULL::date, NULL),
    (13, 'HERRAMIENTAS EN GENERAL', 4, true, true, NULL, NULL::date, NULL),
    (14, 'REPRODUCTORES Y HEMBRAS DE PEDIGREE', 8, true, true, NULL, NULL::date, NULL),
    (15, 'EQUIPOS DE COMPUTACION', 4, true, true, NULL, NULL::date, '1'),
    (16, 'CANALES DE REGADIO Y POZOS', 20, true, true, NULL, NULL::date, NULL),
    (17, 'ESTANQUES, BAÑADEROS Y ABREVADEROS', 10, true, true, NULL, NULL::date, NULL),
    (18, 'ALAMBRADOS, TRANQUERAS Y VALLAS', 10, true, true, NULL, NULL::date, NULL),
    (19, 'VIVIENDAS PARA EL PERSONAL', 20, true, true, NULL, NULL::date, NULL),
    (20, 'MUEBLES Y ENSERES EN VIVIENDAS DE PERSONAL', 10, true, true, NULL, NULL::date, NULL),
    (21, 'SILOS, ALMACENES Y GALPONES', 20, true, true, NULL, NULL::date, NULL),
    (22, 'TINGLADOS Y COBERTIZOS DE MADERA', 5, true, true, NULL, NULL::date, NULL),
    (23, 'TINGLADOS Y COBERTIZOS DE METAL', 10, true, true, NULL, NULL::date, NULL),
    (24, 'INSTALACION DE ELECTRIFICACION Y TELEFONIA RURAL', 10, true, true, NULL, NULL::date, NULL),
    (25, 'CAMINOS INTERIORES', 10, true, true, NULL, NULL::date, NULL),
    (26, 'CAÑA DE AZUCAR', 5, true, true, NULL, NULL::date, NULL),
    (27, 'VIDES', 8, true, true, NULL, NULL::date, NULL),
    (28, 'FRUTALES', 10, true, true, NULL, NULL::date, NULL),
    (29, 'LINEAS DE RECOLECCION DE LA INDUSTRIA PETROLERA', 5, true, true, NULL, NULL::date, NULL),
    (30, 'POZOS PETROLEROS', 5, true, true, NULL, NULL::date, NULL),
    (31, 'EQUIPOS DE CAMPO DE LA INDUSTRIA PETROLERA', 8, true, true, NULL, NULL::date, NULL),
    (32, 'PLANTA DE PROCESAMIENTO DE LA INDUSTRIA PETROLERA', 8, true, true, NULL, NULL::date, NULL),
    (33, 'DUCTOS DE LA INDUSTRIA PETROLERA', 10, true, true, NULL, NULL::date, NULL),
    (34, 'TERRENOS', 0, false, true, NULL, NULL::date, NULL),
    (36, 'OTROS ACTIVOS FIJOS', 0, false, false, NULL, NULL::date, NULL),
    (37, 'ACTIVOS INTANGIBLES', 5, true, true, 'Vida util cambiado de 4 anos a 5 anos en fecha 19/12/2000, por instrucciones de Ximena Rodriguez y Lic. Mario Costas.
Existe una nota de respaldo del Colegio de Auditores y/o Contadores.', NULL::date, NULL),
    (38, 'EQUIPO E INSTALACIONES', 8, true, true, NULL, NULL::date, NULL),
    (39, 'OTRAS PLANTACIONES', 8, true, true, NULL, NULL::date, NULL),
    (40, 'ACTIVOS MUSEOLOGICOS Y CULTURALES', 0, false, false, NULL, NULL::date, NULL)
) AS c(cod_cont, nombre, vida_util, depreciar, actualizar, observ, feult, usuar)
WHERE NOT EXISTS (SELECT 1 FROM grupo g WHERE g.cod_cont = c.cod_cont);
CREATE UNIQUE INDEX IF NOT EXISTS uq_auxiliar_unidad_grupo_codigo ON auxiliar (unidad_id, grupo_id, cod_aux);
COMMIT;

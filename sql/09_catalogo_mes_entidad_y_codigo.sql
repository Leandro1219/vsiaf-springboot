-- Catálogo histórico de MES.DBF y ENTIDADES.DBF (gestión 2015).
BEGIN;
LOCK TABLE mes IN SHARE ROW EXCLUSIVE MODE;
INSERT INTO mes (mes,nom_mes)
SELECT fuente.mes,fuente.nombre
FROM (VALUES (1,'Enero'),(2,'Febrero'),(3,'Marzo'),(4,'Abril'),
             (5,'Mayo'),(6,'Junio'),(7,'Julio'),(8,'Agosto'),
             (9,'Septiembre'),(10,'Octubre'),(11,'Noviembre'),(12,'Diciembre')) AS fuente(mes,nombre)
WHERE NOT EXISTS (SELECT 1 FROM mes m WHERE m.mes=fuente.mes);
UPDATE entidades SET gestion=coalesce(gestion,2015),sigla_ent=coalesce(sigla_ent,'UATF'),
    sector_ent=coalesce(sector_ent,1),subsec_ent=coalesce(subsec_ent,1),area_ent=coalesce(area_ent,4),
    subarea_ent=coalesce(subarea_ent,0),nivel_inst=coalesce(nivel_inst,0)
WHERE codigo='143' AND (gestion IS NULL OR sigla_ent IS NULL OR sector_ent IS NULL OR subsec_ent IS NULL
    OR area_ent IS NULL OR subarea_ent IS NULL OR nivel_inst IS NULL);
CREATE UNIQUE INDEX IF NOT EXISTS uq_activo_unidad_codigo_fox ON activo_fijo(unidad_id,upper(btrim(codigo)));
COMMIT;

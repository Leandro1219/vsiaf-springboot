-- Únicamente sobre una base NUEVA que contenga el esquema y el catálogo CLA_DEPTS.
BEGIN;
DO $$
BEGIN
    IF current_database() NOT LIKE 'vsiaf_defensa_%' OR EXISTS (SELECT FROM entidades)
       OR EXISTS (SELECT FROM oficina) OR EXISTS (SELECT FROM usuario) THEN
        RAISE EXCEPTION 'Se requiere una base de defensa nueva y vacía';
    END IF;
END $$;

INSERT INTO entidades(codigo,desc_ent) VALUES ('143','Universidad Autónoma Tomás Frías');
INSERT INTO unidad_admin(unidad,descrip,entidad_id)
SELECT 'SIS','CARRERA DE INGENIERIA DE SISTEMAS',id FROM entidades WHERE codigo='143';
COMMIT;

\ir 06_catalogo_grupos_y_clave_auxiliar.sql
\ir 07_catalogos_activos.sql
\ir 09_catalogo_mes_entidad_y_codigo.sql

BEGIN;
INSERT INTO oficina(entidad,unidad,unidad_id,cod_ofic,nom_ofic,api_estado,usuar)
SELECT '143','SIS',id,1,'Oficina de demostración',1,'defensa' FROM unidad_admin;
INSERT INTO responsable(oficina_id,cod_resp,nom_resp,cargo,ci,departamento_exp_id,api_estado,usuar)
SELECT o.id,1,'Responsable de demostración','Técnico','000001',d.id,1,'defensa'
FROM oficina o CROSS JOIN (SELECT id FROM cla_depts ORDER BY codigo LIMIT 1) d;
INSERT INTO auxiliar(unidad_id,grupo_id,cod_aux,nom_aux,usuar)
SELECT u.id,g.id,1,'Auxiliar de demostración','defensa' FROM unidad_admin u,grupo g WHERE g.cod_cont=3;
INSERT INTO activo_fijo(codigo,descrip,dia,mes,ano,costo,depacu,vida_util,api_estado,brev,band_ufv,banderas,
                       oficina_id,responsable_id,grupo_id,auxiliar_id,estado_id,unidad_id,usuar,feult)
SELECT 'DEFENSA01','Activo de demostración',2,12,2026,600000.60,0,8,0,false,false,'0',
       r.oficina_id,r.id,a.grupo_id,a.id,e.id,a.unidad_id,'defensa',DATE '2026-12-02'
FROM responsable r,auxiliar a,estado e WHERE e.cod_estado=1;
DO $$
BEGIN
    IF (SELECT count(*) FROM activo_fijo) <> 1 OR (SELECT count(*) FROM cla_depts) <> 10
       OR (SELECT count(*) FROM grupo) <> 39 OR (SELECT count(*) FROM organismo_fin) <> 142
       OR (SELECT count(*) FROM estado) <> 3 OR (SELECT count(*) FROM mes) <> 12 THEN
        RAISE EXCEPTION 'Los catálogos o los datos de demostración están incompletos';
    END IF;
END $$;
COMMIT;

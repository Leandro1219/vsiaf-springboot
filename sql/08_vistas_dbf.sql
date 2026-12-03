-- Vistas temporales de lectura, limitadas al contexto seleccionado por la sesión.

create temporary view dbf_OFICINA as
select coalesce(o.entidad,e.codigo) as "ENTIDAD",
       coalesce(o.unidad,u.unidad) as "UNIDAD",
       o.cod_ofic as "CODOFIC",
       o.nom_ofic as "NOMOFIC",
       o.observ as "OBSERV",
       o.feult as "FEULT",
       o.usuar as "USUAR",
       o.api_estado as "API_ESTADO"
from oficina o left join unidad_admin u on u.id=o.unidad_id left join entidades e on e.id=u.entidad_id
where coalesce(o.entidad,e.codigo) = current_setting('vsiaf.entidad') and coalesce(o.unidad,u.unidad) = current_setting('vsiaf.unidad')
order by o.id;

create temporary view dbf_RESP as
select coalesce(o.entidad,e.codigo) as "ENTIDAD",
       coalesce(o.unidad,u.unidad) as "UNIDAD",
       o.cod_ofic as "CODOFIC",
       r.cod_resp as "CODRESP",
       r.nom_resp as "NOMRESP",
       r.cargo as "CARGO",
       r.observ as "OBSERV",
       r.ci as "CI",
       r.feult as "FEULT",
       r.usuar as "USUAR",
       d.codigo as "COD_EXP",
       r.api_estado as "API_ESTADO"
from responsable r join oficina o on o.id=r.oficina_id left join unidad_admin u on u.id=o.unidad_id left join entidades e on e.id=u.entidad_id left join cla_depts d on d.id=r.departamento_exp_id
where coalesce(o.entidad,e.codigo) = current_setting('vsiaf.entidad') and coalesce(o.unidad,u.unidad) = current_setting('vsiaf.unidad')
order by r.id;

create temporary view dbf_CODCONT as
select g.cod_cont as "CODCONT",
       g.nombre as "NOMBRE",
       g.vida_util as "VIDAUTIL",
       g.observ as "OBSERV",
       g.depreciar as "DEPRECIAR",
       g.actualizar as "ACTUALIZAR",
       g.feult as "FEULT",
       g.usuar as "USUAR"
from grupo g
order by g.id;

create temporary view dbf_AUXILIAR as
select e.codigo as "ENTIDAD",
       u.unidad as "UNIDAD",
       g.cod_cont as "CODCONT",
       a.cod_aux as "CODAUX",
       a.nom_aux as "NOMAUX",
       a.observ as "OBSERV",
       a.feult as "FEULT",
       a.usuar as "USUAR"
from auxiliar a join grupo g on g.id=a.grupo_id join unidad_admin u on u.id=a.unidad_id join entidades e on e.id=u.entidad_id
where e.codigo = current_setting('vsiaf.entidad') and u.unidad = current_setting('vsiaf.unidad')
order by a.id;

create temporary view dbf_ACTUAL as
select u.unidad as "UNIDAD",
       e.codigo as "ENTIDAD",
       a.codigo as "CODIGO",
       g.cod_cont as "CODCONT",
       x.cod_aux as "CODAUX",
       a.vida_util as "VIDAUTIL",
       a.descrip as "DESCRIP",
       a.costo as "COSTO",
       a.depacu as "DEPACU",
       a.mes as "MES",
       a.ano as "ANO",
       a.brev as "B_REV",
       a.dia as "DIA",
       o.cod_ofic as "CODOFIC",
       r.cod_resp as "CODRESP",
       a.observ as "OBSERV",
       a.dia_ant as "DIA_ANT",
       a.mes_ant as "MES_ANT",
       a.ano_ant as "ANO_ANT",
       a.vut_ant as "VUT_ANT",
       a.costo_ant as "COSTO_ANT",
       a.band_ufv as "BAND_UFV",
       s.cod_estado as "CODESTADO",
       a.cod_rube as "COD_RUBE",
       a.nro_conv as "NRO_CONV",
       f.codigo as "ORG_FIN",
       a.feult as "FEULT",
       a.usuar as "USUAR",
       case a.api_estado when 0 then 1 when 1 then 3 else a.api_estado end as "API_ESTADO",
       a.codigo_sec as "CODIGOSEC",
       a.banderas as "BANDERAS",
       a.fec_mod as "FEC_MOD",
       a.usu_mod as "USU_MOD"
from activo_fijo a join unidad_admin u on u.id=a.unidad_id join entidades e on e.id=u.entidad_id join grupo g on g.id=a.grupo_id left join auxiliar x on x.id=a.auxiliar_id join oficina o on o.id=a.oficina_id join responsable r on r.id=a.responsable_id join estado s on s.id=a.estado_id left join organismo_fin f on f.id=a.organismo_fin_id
where e.codigo = current_setting('vsiaf.entidad') and u.unidad = current_setting('vsiaf.unidad')
order by a.id;

create temporary view dbf_ESTADO as
select s.cod_estado as "CODESTADO",
       s.nom_estado as "NOMESTADO"
from estado s
order by s.id;

create temporary view dbf_ORGANISMO_FIN as
select f.gestion as "GESTION",
       f.codigo as "OF",
       f.descripcion as "DES",
       f.sigla as "SIGLA"
from organismo_fin f
order by f.id;

create temporary view dbf_CLA_DEPTS as
select d.codigo as "CODIGO",
       upper(d.descripcion) as "DESC",
       d.sigla as "SIGLA"
from cla_depts d
order by d.id;

create temporary view dbf_MES as
select m.mes as "MES",
       m.nom_mes as "NOMMES"
from mes m
order by m.id;

create temporary view dbf_UNIDADADMIN as
select e.codigo as "ENTIDAD",
       u.unidad as "UNIDAD",
       u.descrip as "DESCRIP",
       u.ciudad as "CIUDAD",
       u.estado_uni as "ESTADOUNI"
from unidad_admin u join entidades e on e.id=u.entidad_id
where e.codigo = current_setting('vsiaf.entidad') and u.unidad = current_setting('vsiaf.unidad')
order by u.id;

create temporary view dbf_ENTIDADES as
select e.gestion as "GESTION",
       e.codigo as "ENTIDAD",
       e.desc_ent as "DESC_ENT",
       e.sigla_ent as "SIGLA_ENT",
       e.sector_ent as "SECTOR_ENT",
       e.subsec_ent as "SUBSEC_ENT",
       e.area_ent as "AREA_ENT",
       e.subarea_ent as "SUBAREAENT",
       e.nivel_inst as "NIVEL_INST"
from entidades e
where e.codigo = current_setting('vsiaf.entidad')
order by e.id;

create temporary view dbf_CONFIG as
select e.codigo as "ENTIDAD",
       e.desc_ent as "DESCENT",
       u.unidad as "UNIDAD",
       u.descrip as "DESCUNI",
       current_setting('vsiaf.usuario') as "USUARIO"
from unidad_admin u join entidades e on e.id=u.entidad_id
where e.codigo=current_setting('vsiaf.entidad') and u.unidad=current_setting('vsiaf.unidad');

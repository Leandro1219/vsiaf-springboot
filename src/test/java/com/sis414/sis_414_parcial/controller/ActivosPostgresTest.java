package com.sis414.sis_414_parcial.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.jpa.hibernate.ddl-auto=none","vsiaf.usuario=prueba"})
@AutoConfigureMockMvc(addFilters = false)
@Transactional
@EnabledIfEnvironmentVariable(named="VSIAF_TEST_POSTGRES",matches="1")
class ActivosPostgresTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;
    @Autowired EntityManager em;
    static final String API="/api/activos-fijos";
    long unidad, otraUnidad, grupo, otroGrupo, auxiliar, oficina, responsable;
    ObjectNode alta;

    long id(String sql, Object... args) { return db.queryForObject(sql,Long.class,args); }

    @BeforeEach void preparar() {
        unidad = id("select u.id from unidad_admin u join entidades e on e.id=u.entidad_id where e.codigo='143' and u.unidad='SIS'");
        otraUnidad = id("insert into unidad_admin(unidad, entidad_id) select 'AFEXT',entidad_id from unidad_admin where id=? returning id",unidad);
        grupo = id("select id from grupo where cod_cont=1");
        otroGrupo = id("select id from grupo where cod_cont=2");
        auxiliar = id("insert into auxiliar(grupo_id,unidad_id,cod_aux,nom_aux) values (?,?,998,'Auxiliar temporal') returning id",grupo,unidad);
        oficina = id("insert into oficina(entidad,unidad,cod_ofic,nom_ofic,api_estado) values ('143','SIS',9911,'Oficina temporal',1) returning id");
        responsable = id("insert into responsable(oficina_id,cod_resp,nom_resp,cargo,api_estado) values (?,1,'Nombre temporal','Cargo temporal',1) returning id",oficina);
        alta = json.createObjectNode().put("codigo","000AF").put("descrip","Prueba transaccional")
            .put("dia",29).put("mes",2).put("ano",2024).put("costo","999999999999.99")
            .put("grupoId",grupo).put("auxiliarId",auxiliar).put("codOfic",9911)
            .put("responsableId",responsable).put("estadoId",id("select id from estado where cod_estado=1"));
    }

    JsonNode enviar(String ruta,ObjectNode cuerpo,int status) throws Exception {
        var bytes=mvc.perform(post(ruta).contentType("application/json").content(json.writeValueAsBytes(cuerpo)))
                .andExpect(status().is(status)).andReturn().getResponse().getContentAsByteArray();
        return bytes.length == 0 ? json.nullNode() : json.readTree(bytes);
    }

    @Test void altaConsultaYBloqueosOficiales() throws Exception {
        long activo=enviar(API,alta,201).get("id").asLong();
        em.clear();
        var fila=db.queryForMap("select codigo,api_estado,usuar,feult,unidad_id,vida_util,depacu from activo_fijo where id=?",activo);
        assertEquals("000AF",fila.get("codigo")); assertEquals(0,fila.get("api_estado"));
        assertEquals("prueba",fila.get("usuar")); assertNotNull(fila.get("feult"));
        assertEquals(unidad,fila.get("unidad_id")); assertEquals(new java.math.BigDecimal("0.00"), fila.get("depacu"));
        mvc.perform(get(API+"/"+activo+"/ficha")).andExpect(jsonPath("$.situacion").value("ELABORADO"))
           .andExpect(jsonPath("$.calculo.vidaAnios").value(40)).andExpect(jsonPath("$.cargo").value("Cargo temporal"))
           .andExpect(jsonPath("$.calculo.valorNeto").isEmpty()).andExpect(jsonPath("$.indiceUfv").isNumber());
        enviar(API,alta,409);
        var operacion=json.createObjectNode().put("activoId",activo).put("codigo","000AF").put("unidadId",unidad);
        enviar("/api/bajas",operacion,409); enviar("/api/revalorizaciones",operacion,409);
        mvc.perform(patch(API+"/"+activo+"/aprobar")).andExpect(status().isConflict());
        assertEquals(0,enviar("/api/generar-reportes",json.createObjectNode().put("activoId",activo),200).path("filas").size());
        db.update("update responsable set api_estado=3 where id=?",responsable);
        em.clear();
        mvc.perform(get(API+"/"+activo+"/ficha")).andExpect(status().isOk()).andExpect(jsonPath("$.responsable").value("Nombre temporal"));
    }

    @Test void casoOriginalYFechasAmbiguas() throws Exception {
        long auxiliarMuebles = id("insert into auxiliar(grupo_id,unidad_id,cod_aux,nom_aux) values (?,?,998,'Muebles temporal') returning id", otroGrupo, unidad);
        var datos=alta.deepCopy().put("grupoId",otroGrupo).put("auxiliarId",auxiliarMuebles).put("codigo","CASO-PRUEB001").put("dia",1).put("mes",12).put("ano",2026).put("costo","600000.44");
        long id=enviar(API,datos,201).get("id").asLong();
        mvc.perform(get(API+"/"+id+"/ficha?dia=1&mes=12&ano=2026"))
                .andExpect(jsonPath("$.situacion").value("ELABORADO"))
                .andExpect(jsonPath("$.indiceUfv").value(2.35998))
                .andExpect(jsonPath("$.calculo.factorActual").value(1))
                .andExpect(jsonPath("$.calculo.diasTranscurridos").value(1))
                .andExpect(jsonPath("$.calculo.porcentajeDeprecia").value(10))
                .andExpect(jsonPath("$.calculo.depGestion").value(164.38))
                .andExpect(jsonPath("$.calculo.valorNeto").value(599836.06));
        for(String fecha:new String[]{"2020-12-15","2017-10-10","2027-01-01"})
            mvc.perform(get(API+"/ufv").param("fecha",fecha)).andExpect(jsonPath("$.indice").isEmpty());
    }

    @Test void casoZxcDeMaquinaria() throws Exception {
        long maquinaria=id("select id from grupo where cod_cont=3");
        long aux=id("insert into auxiliar(grupo_id,unidad_id,cod_aux,nom_aux) values (?,?,997,'Maquinaria temporal') returning id",maquinaria,unidad);
        var datos=alta.deepCopy().put("codigo"," caso-zxc ").put("dia",2).put("mes",12).put("ano",2026)
                .put("grupoId",maquinaria).put("auxiliarId",aux).put("costo","600000.60");
        var registro=enviar(API,datos,201);
        assertEquals("CASO-ZXC",registro.path("codigo").asText());
        assertFalse(registro.path("brev").asBoolean(true)); assertFalse(registro.path("bandUfv").asBoolean(true));
        assertEquals("0",registro.path("banderas").asText());
        mvc.perform(get(API+"/disponibilidad").param("codigo","  caso-zxc  ")).andExpect(jsonPath("$.disponible").value(false));
        mvc.perform(get(API+"/"+registro.path("id").asLong()+"/ficha?dia=2&mes=12&ano=2026"))
                .andExpect(jsonPath("$.calculo.vidaAnios").value(8)).andExpect(jsonPath("$.indiceUfv").value(2.35998))
                .andExpect(jsonPath("$.calculo.factorActual").value(1)).andExpect(jsonPath("$.calculo.diasTranscurridos").value(1))
                .andExpect(jsonPath("$.calculo.porcentajeDeprecia").value(12.5)).andExpect(jsonPath("$.calculo.valorActual").value(600000.60))
                .andExpect(jsonPath("$.calculo.depGestion").value(205.48)).andExpect(jsonPath("$.calculo.depAcumulada").value(205.48))
                .andExpect(jsonPath("$.calculo.valorNeto").value(599795.12));
    }

    @Test void inactivacionProtegidaYContextual() throws Exception {
        String ruta="/api/responsables/"+responsable+"/inactivar";
        mvc.perform(patch(ruta).param("codOfic","3000")).andExpect(status().isNotFound());
        mvc.perform(patch(ruta).param("codOfic","9911")).andExpect(status().isOk());
        mvc.perform(patch("/api/responsables/"+responsable+"/activar").param("codOfic","9911")).andExpect(status().isOk());
        long activo=enviar(API,alta,201).path("id").asLong();
        mvc.perform(patch(ruta).param("codOfic","9911")).andExpect(status().isOk());
        mvc.perform(patch("/api/responsables/"+responsable+"/activar").param("codOfic","9911")).andExpect(status().isOk());
        db.update("update activo_fijo set api_estado=1 where id=?",activo);
        db.update("update activo_fijo set unidad_id=? where id=?",otraUnidad,activo);
        mvc.perform(patch(ruta).param("codOfic","9911")).andExpect(status().isOk());
        db.update("update activo_fijo set unidad_id=? where id=?",unidad,activo);
        mvc.perform(patch("/api/responsables/"+responsable+"/activar").param("codOfic","9911")).andExpect(status().isOk());
        mvc.perform(patch(ruta).param("codOfic","9911")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No se puede inactivar el responsable ya que tiene activos relacionados."));
    }

    @Test void validacionOrdenada() throws Exception {
        var datos=alta.deepCopy().put("descrip","").putNull("estadoId").put("costo","0.00");
        assertEquals("descripcion",enviar(API,datos,400).path("campo").asText());
        assertEquals("estado",enviar(API,datos.put("descrip","prueba"),400).path("campo").asText());
        assertEquals("costo",enviar(API,datos.put("estadoId",alta.get("estadoId").longValue()),400).path("campo").asText());
    }

    @Test void rechazaValoresEInyeccion() throws Exception {
        for(String costo:new String[]{"-1","0.001","1000000000000.00","no-numérico"})
            enviar(API,alta.deepCopy().put("costo",costo),400);
        enviar(API,alta.deepCopy().put("ano",2023),400);
        enviar(API,alta.deepCopy().put("dia",2.5),400);
        enviar(API,alta.deepCopy().put("grupoId",grupo+0.5),400);
        enviar(API,alta.deepCopy().put("codigo","0".repeat(16)),400);
        enviar(API,alta.deepCopy().put("descrip","D".repeat(151)),400);
        enviar(API,alta.deepCopy().put("codigoSec","A".repeat(16)),400);
        enviar(API,alta.deepCopy().put("codRube","A".repeat(16)),400);
        enviar(API,alta.deepCopy().put("nroConv","A".repeat(11)),400);
        for(String campo:new String[]{"apiEstado","unidadId","depacu","feult","vidaUtil","cargo","indiceUfv","usuar"})
            enviar(API,alta.deepCopy().put(campo,1),400);
        for(String campo:new String[]{"grupoId","auxiliarId","responsableId","estadoId","organismoFinId"})
            enviar(API,alta.deepCopy().put(campo,-1),400);
    }

    @Test void rechazaRelacionesEInactivos() throws Exception {
        var externa=id("insert into auxiliar(grupo_id,unidad_id,cod_aux) values (?,?,1) returning id",grupo,otraUnidad);
        enviar(API,alta.deepCopy().put("auxiliarId",externa),400);
        enviar(API,alta.deepCopy().put("grupoId",otroGrupo),400);
        var otra=id("insert into oficina(entidad,unidad,cod_ofic,api_estado) values ('143','SIS',9912,1) returning id");
        enviar(API,alta.deepCopy().put("codOfic",9912),400);
        var fuera=id("insert into oficina(entidad,unidad,cod_ofic,api_estado) values ('143','AFEXT',9912,1) returning id");
        var porId=alta.deepCopy(); porId.remove("codOfic");
        enviar(API,porId.put("oficinaId",fuera),404);
        enviar(API,alta.deepCopy().put("oficinaId",otra),400);
        db.update("update oficina set api_estado=3 where id=?",oficina); em.clear();
        enviar(API,alta,400);
        db.update("update oficina set api_estado=1 where id=?",oficina);
        db.update("update responsable set api_estado=3 where id=?",responsable); em.clear();
        enviar(API,alta,400);
    }

    @Test void contextoNavegacionYCors() throws Exception {
        var segundo=enviar(API,alta.deepCopy().put("codigo","ZZ-AF2"),201).get("id").asLong();
        var primero=enviar(API,alta.deepCopy().put("codigo","ZZ-AF1"),201).get("id").asLong();
        long ajeno=id("insert into activo_fijo(unidad_id,grupo_id,oficina_id,responsable_id,estado_id,codigo) select ?,grupo_id,oficina_id,responsable_id,estado_id,'ZZ-AF1X' from activo_fijo where id=? returning id",otraUnidad,primero);
        mvc.perform(get(API+"/"+ajeno+"/ficha")).andExpect(status().isNotFound());
        mvc.perform(get(API+"/"+primero+"/siguiente")).andExpect(jsonPath("$.id").value(segundo));
        mvc.perform(get(API+"/"+segundo+"/anterior")).andExpect(jsonPath("$.id").value(primero));
        mvc.perform(options(API).header("Origin","http://localhost:4200").header("Access-Control-Request-Method","POST")
           .header("Access-Control-Request-Headers","content-type")).andExpect(status().isOk())
           .andExpect(header().string("Access-Control-Allow-Origin","http://localhost:4200"));
    }
}

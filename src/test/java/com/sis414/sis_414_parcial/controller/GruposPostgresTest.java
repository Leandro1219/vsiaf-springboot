package com.sis414.sis_414_parcial.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.jpa.hibernate.ddl-auto=none","spring.sql.init.mode=never","vsiaf.usuario=prueba"})
@AutoConfigureMockMvc(addFilters = false)
@Transactional
@EnabledIfEnvironmentVariable(named="VSIAF_TEST_POSTGRES",matches="1")
class GruposPostgresTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;

    private long grupo(int codigo) {
        return db.queryForObject("insert into grupo(cod_cont,nombre) values (?, 'PRUEBA TRANSACCIONAL') returning id", Long.class, codigo);
    }

    private JsonNode alta(long grupo, String nombre, int status) throws Exception {
        var req = post("/api/grupos/{id}/auxiliares",grupo).contentType("application/json")
                .content(json.writeValueAsBytes(Map.of("nomAux",nombre)));
        return respuesta(req,status);
    }

    private JsonNode respuesta(MockHttpServletRequestBuilder req, int status) throws Exception {
        return json.readTree(mvc.perform(req).andExpect(status().is(status))
                .andReturn().getResponse().getContentAsByteArray());
    }

    @Test void catalogoYDetalle() throws Exception {
        var lista = respuesta(get("/api/grupos"),200);
        assertTrue(lista.size() >= 39);
        int anterior=-1;
        for(var g:lista){assertTrue(g.get("codCont").asInt()>=anterior);anterior=g.get("codCont").asInt();}
        var detalle=respuesta(get("/api/grupos/{id}/detalle", lista.get(0).get("id").asLong()),200);
        assertEquals("EDIFICACIONES",detalle.get("nombre").asText());
        assertEquals(40,detalle.get("vidaUtil").asInt());
        assertTrue(detalle.get("deprecia").asBoolean());
        assertTrue(detalle.get("actualiza").asBoolean());
    }

    @Test void dosRutasMismaSecuenciaYAuditoria() throws Exception {
        long a=grupo(98), b=grupo(99);
        var uno=alta(a,"  EQUIPO  ",201);
        assertEquals(1,uno.get("codAux").asInt());
        assertEquals("EQUIPO",uno.get("nomAux").asText());
        var dos=respuesta(post("/api/auxiliares").contentType("application/json")
                .content(json.writeValueAsBytes(Map.of("grupoId",a,"codAux",900,"nomAux","EQUIPO","usuar","ajeno"))),201);
        assertEquals(2,dos.get("codAux").asInt());
        assertEquals("prueba",dos.get("usuar").asText());
        assertEquals(1,alta(b,"OTRO",201).get("codAux").asInt());
        assertEquals(2,respuesta(get("/api/grupos/{id}/auxiliares",a),200).size());
        var row=db.queryForMap("select grupo_id,unidad_id,feult from auxiliar where id=?",uno.get("id").asLong());
        assertEquals(a,row.get("grupo_id"));
        assertEquals(uno.get("unidadId").asLong(),row.get("unidad_id"));
        assertNotNull(row.get("feult"));
    }

    @Test void otrasUnidadesNoSeMezclan() throws Exception {
        long a=grupo(98);
        long propia=alta(a,"UNO",201).get("unidadId").asLong();
        long otra=db.queryForObject("insert into unidad_admin(entidad_id,unidad) select entidad_id,'TST' from unidad_admin where id=? returning id",Long.class,propia);
        db.update("insert into auxiliar(grupo_id,unidad_id,cod_aux,nom_aux) values (?,?,999,'EXTERNO')",a,otra);
        assertEquals(1,respuesta(get("/api/grupos/{id}/auxiliares",a),200).size());
        assertEquals(2,alta(a,"DOS",201).get("codAux").asInt());
        respuesta(post("/api/auxiliares").contentType("application/json").content(json.writeValueAsBytes(
                Map.of("grupoId",a,"unidadId",otra,"nomAux","INCORRECTO"))),400);
    }

    @Test void validacionesYAgotamiento() throws Exception {
        long a=grupo(98);
        alta(a,"   ",400);
        alta(a,"A".repeat(51),400);
        alta(-1,"GRUPO INEXISTENTE",404);
        var row=alta(a,"NUEVO",201);
        db.update("update auxiliar set cod_aux=999 where id=?",row.get("id").asLong());
        alta(a,"AGOTADO",409);
    }

    @Test void corsDeConsultaYAlta() throws Exception {
        mvc.perform(get("/api/grupos").header("Origin","http://localhost:4200"))
                .andExpect(header().string("Access-Control-Allow-Origin","http://localhost:4200"));
        mvc.perform(options("/api/grupos/1/auxiliares").header("Origin","http://localhost:4200")
                .header("Access-Control-Request-Method","POST").header("Access-Control-Request-Headers","content-type"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin","http://localhost:4200"));
    }
}

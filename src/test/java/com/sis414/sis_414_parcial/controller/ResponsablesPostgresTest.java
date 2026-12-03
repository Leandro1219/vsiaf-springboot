package com.sis414.sis_414_parcial.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Prueba optativa con el catálogo local de evaluación. Spring revierte cada transacción. */
@SpringBootTest(properties = {"spring.jpa.hibernate.ddl-auto=none", "spring.sql.init.mode=never",
        "spring.profiles.active=test", "vsiaf.usuario=prueba"})
@AutoConfigureMockMvc(addFilters = false)
@Transactional
@EnabledIfEnvironmentVariable(named = "VSIAF_TEST_POSTGRES", matches = "1")
class ResponsablesPostgresTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private JsonNode respuesta(MockHttpServletRequestBuilder peticion, int estado) throws Exception {
        var cuerpo = mvc.perform(peticion).andExpect(status().is(estado))
                .andReturn().getResponse().getContentAsByteArray();
        return json.readTree(cuerpo);
    }

    private int nuevaOficina() throws Exception {
        var datos = Map.of("nomOfic", "PRUEBA " + UUID.randomUUID());
        return respuesta(post("/api/oficinas").contentType(APPLICATION_JSON)
                .content(json.writeValueAsBytes(datos)), 201).get("codOfic").asInt();
    }

    private JsonNode alta(int oficina, long expedido) throws Exception {
        var datos = Map.of("nomResp", "RESPONSABLE DE PRUEBA", "cargo", "PRUEBA",
                "ci", "00000001", "departamentoExpId", expedido);
        return respuesta(post("/api/oficinas/{codigo}/responsables", oficina)
                .contentType(APPLICATION_JSON).content(json.writeValueAsBytes(datos)), 201);
    }

    @Test
    void altaPorOficinaYEstadosPersistidos() throws Exception {
        var catalogo = respuesta(get("/api/departamentos"), 200);
        var siglas = List.of("CHQ","LPZ","CBB","ORU","PTS","TAR","SCZ","BEN","PAN","OTR");
        assertEquals(siglas.size(), catalogo.size());
        for (int i = 0; i < siglas.size(); i++) {
            assertEquals(i + 1, catalogo.get(i).get("codigo").asInt());
            assertEquals(siglas.get(i), catalogo.get(i).get("sigla").asText());
        }
        int a = nuevaOficina();
        int b = nuevaOficina();
        long chuquisaca = catalogo.get(0).get("id").asLong();
        var primero = alta(a, chuquisaca);
        var segundo = alta(a, catalogo.get(9).get("id").asLong());
        var tercero = alta(b, chuquisaca);
        assertEquals(1, primero.get("codResp").asInt());
        assertEquals(2, segundo.get("codResp").asInt());
        assertEquals(1, tercero.get("codResp").asInt());
        long id = primero.get("id").asLong();
        assertNotEquals(id, tercero.get("id").asLong());
        var fila = jdbc.queryForMap("select * from responsable where id = ?", id);
        assertEquals(3, fila.get("api_estado"));
        assertEquals(chuquisaca, fila.get("departamento_exp_id"));
        assertEquals("prueba", fila.get("usuar"));
        assertNotNull(fila.get("feult"));
        // Simula un registro anterior únicamente sobre la fila temporal de esta prueba.
        jdbc.update("update responsable set api_estado=0, usuar='anterior' where id=?", id);
        // Las consultas deben volver a leer el estado legado desde PostgreSQL.
        em.clear();
        var detalle = respuesta(get("/api/oficinas/{codigo}/detalle", a), 200);
        assertEquals(3, detalle.get("apiEstado").asInt());
        assertEquals("INACTIVO", detalle.at("/responsables/0/estado").asText());
        assertEquals("OTR", detalle.at("/responsables/1/expedido").asText());
        mvc.perform(patch("/api/responsables/{id}/activar", id).param("codOfic", "" + b))
                .andExpect(status().isNotFound());
        assertEquals(0, jdbc.queryForObject("select api_estado from responsable where id=?", Integer.class, id));
        assertEquals("ACTIVO", respuesta(patch("/api/responsables/{id}/activar", id)
                .param("codOfic", "" + a), 200).get("estado").asText());
        em.flush();
        assertEquals(1, jdbc.queryForObject("select api_estado from responsable where id=?", Integer.class, id));
        assertEquals("prueba", jdbc.queryForObject("select usuar from responsable where id=?", String.class, id));
        assertEquals("INACTIVO", respuesta(patch("/api/responsables/{id}/inactivar", id)
                .param("codOfic", "" + a), 200).get("estado").asText());
        em.flush();
        assertEquals(3, jdbc.queryForObject("select api_estado from responsable where id=?", Integer.class, id));
    }

    @Test
    void limiteDeCodigoYContextoDeLaOficina() throws Exception {
        int oficina = nuevaOficina();
        long expedido = respuesta(get("/api/departamentos"), 200).get(0).get("id").asLong();
        var responsable = alta(oficina, expedido);
        long id = responsable.get("id").asLong();
        long oficinaId = responsable.get("oficinaId").asLong();
        jdbc.update("update responsable set cod_resp=99999 where id=?", id);
        em.clear();
        var datos = Map.of("nomResp", "LIMITE", "cargo", "PRUEBA", "ci", "00000001",
                "departamentoExpId", expedido);
        mvc.perform(post("/api/oficinas/{codigo}/responsables", oficina)
                .contentType(APPLICATION_JSON).content(json.writeValueAsBytes(datos)))
                .andExpect(status().isConflict());
        assertEquals(1, jdbc.queryForObject("select count(*) from responsable where oficina_id=?", Integer.class, oficinaId));

        jdbc.update("update oficina set unidad='OTRA' where id=?", oficinaId);
        em.clear();
        mvc.perform(patch("/api/responsables/{id}/activar", id)).andExpect(status().isNotFound());
        mvc.perform(get("/api/oficinas/{codigo}/responsables", oficina)).andExpect(status().isNotFound());
        assertEquals(3, jdbc.queryForObject("select api_estado from responsable where id=?", Integer.class, id));
    }

    @Test
    void oficinaMantieneNombreUnicoYEstadosIndependientes() throws Exception {
        int oficina = nuevaOficina();
        var nombre = "MODIFICADA " + UUID.randomUUID();
        var cambio = json.writeValueAsBytes(Map.of("nomOfic", nombre, "observ", "Temporal"));
        var modificada = respuesta(put("/api/oficinas/{codigo}", oficina)
                .contentType(APPLICATION_JSON).content(cambio), 200);
        assertEquals(nombre, modificada.get("nomOfic").asText());
        assertEquals(oficina, modificada.get("codOfic").asInt());
        mvc.perform(post("/api/oficinas").contentType(APPLICATION_JSON).content(cambio))
                .andExpect(status().isConflict());
        mvc.perform(patch("/api/oficinas/{codigo}/activar", oficina)).andExpect(status().isOk());
        long expedido = respuesta(get("/api/departamentos"), 200).get(0).get("id").asLong();
        long id = alta(oficina, expedido).get("id").asLong();
        mvc.perform(patch("/api/responsables/{id}/activar", id).param("codOfic", "" + oficina))
                .andExpect(status().isOk());
        mvc.perform(patch("/api/oficinas/{codigo}/inactivar", oficina)).andExpect(status().isOk());
        var detalle = respuesta(get("/api/oficinas/{codigo}/detalle", oficina), 200);
        assertEquals(3, detalle.get("apiEstado").asInt());
        assertEquals("ACTIVO", detalle.at("/responsables/0/estado").asText());
    }
}

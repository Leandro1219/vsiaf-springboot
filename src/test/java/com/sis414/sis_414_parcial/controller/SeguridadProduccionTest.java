package com.sis414.sis_414_parcial.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sis414.sis_414_parcial.config.SesionesWeb;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.server.resource.introspection.BadOpaqueTokenException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named="VSIAF_TEST_POSTGRES",matches="1")
class SeguridadProduccionTest {
    static final String CLAVE = UUID.randomUUID().toString();
    @DynamicPropertySource
    static void cuenta(DynamicPropertyRegistry props) {
        String hash = new BCryptPasswordEncoder().encode(CLAVE);
        props.add("vsiaf.web.hash", () -> hash);
        props.add("vsiaf.web.usuario", () -> "docente");
    }
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    String login() throws Exception {
        var res = mvc.perform(post("/api/auth/login").contentType("application/json")
                .content(json.writeValueAsBytes(Map.of("usuario","docente","psw",CLAVE))))
                .andExpect(status().isOk()).andReturn();
        return "Bearer " + json.readTree(res.getResponse().getContentAsByteArray()).get("token").asText();
    }

    @Test void loginYPermisos() throws Exception {
        mvc.perform(get("/api/departamentos")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType("application/json")
                .content("{\"usuario\":\"docente\",\"psw\":\"incorrecta\"}")).andExpect(status().isUnauthorized());
        String bearer=login();
        mvc.perform(get("/api/activos-fijos/contexto").header("Authorization",bearer)).andExpect(status().isOk())
                .andExpect(jsonPath("$.entidad").value("143")).andExpect(jsonPath("$.codigo").value("SIS"));
        mvc.perform(get("/api/usuarios").header("Authorization",bearer)).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/logout").header("Authorization",bearer)).andExpect(status().isNoContent());
        mvc.perform(get("/api/grupos").header("Authorization",bearer)).andExpect(status().isUnauthorized());
    }

    @Test void swaggerSaludYCors() throws Exception {
        mvc.perform(get("/health")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.Sesion.scheme").value("bearer"))
                .andExpect(jsonPath("$.servers[0].url").value("/"));
        mvc.perform(options("/api/activos-fijos/1/aprobar").header("Origin","http://localhost:4200")
                .header("Access-Control-Request-Method","PATCH").header("Access-Control-Request-Headers","authorization"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin","http://localhost:4200"));
        mvc.perform(options("/api/auth/login").header("Origin","https://ajeno.invalid")
                .header("Access-Control-Request-Method","POST")).andExpect(status().isForbidden());
    }

    @Test void caducidadAbsoluta() throws Exception {
        var sesiones = new SesionesWeb(Duration.ofMillis(30));
        String token = sesiones.emitir(new TestingAuthenticationToken("docente",null,"ROLE_DEFENSA"));
        Thread.sleep(100);
        assertThrows(BadOpaqueTokenException.class, () -> sesiones.introspect(token));
    }
}

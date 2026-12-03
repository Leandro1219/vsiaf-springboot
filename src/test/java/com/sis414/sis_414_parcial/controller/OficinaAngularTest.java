package com.sis414.sis_414_parcial.controller;

import com.sis414.sis_414_parcial.config.CorsConfig;
import com.sis414.sis_414_parcial.dto.NuevaOficinaRequest;
import com.sis414.sis_414_parcial.dto.OficinaDto;
import com.sis414.sis_414_parcial.service.OficinaService;
import com.sis414.sis_414_parcial.service.DepartamentoService;
import com.sis414.sis_414_parcial.service.OficinaResponsablePantallaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {OficinaController.class, DepartamentoController.class, ResponsablePantallaController.class}, properties = {
    "vsiaf.cors.allowed-origins=http://localhost:4200,http://127.0.0.1:4200"
})
@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc(addFilters = false)
@Import(CorsConfig.class)
class OficinaAngularTest {
    @Autowired MockMvc mvc;
    @MockitoBean OficinaService service;

    @MockitoBean DepartamentoService departamentos;
    @MockitoBean OficinaResponsablePantallaService pantalla;

    @Test
    void angularPuedeLeerExpedido() throws Exception {
        mvc.perform(get("/api/departamentos").header(HttpHeaders.ORIGIN, "http://localhost:4200"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"activar", "inactivar"})
    void permitePreflightDeEstadoDesdeAngular(String accion) throws Exception {
        mvc.perform(options("/api/responsables/7/" + accion)
                .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PATCH"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));
    }

    @Test
    void preflightDeAngularAceptado() throws Exception {
        mvc.perform(options("/api/oficinas")
                .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));
    }

    @Test
    void origenNoConfiguradoRechazado() throws Exception {
        mvc.perform(options("/api/oficinas")
                .header(HttpHeaders.ORIGIN, "https://otro.example")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void postNoTransfiereEntidadNiUnidadDelClienteAlServicio() throws Exception {
        var request = new NuevaOficinaRequest("PRUEBA", "Ficticia");
        when(service.create(request)).thenReturn(new OficinaDto("0025", "00001", 5,
                "PRUEBA", "Ficticia", LocalDate.of(2026, 11, 24), "demo", 3));
        mvc.perform(post("/api/oficinas")
                .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nomOfic":"PRUEBA","observ":"Ficticia","entidad":"9999","unidad":"99999"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.entidad").value("0025"))
                .andExpect(jsonPath("$.unidad").value("00001"))
                .andExpect(jsonPath("$.id").doesNotExist());
        verify(service).create(request);
    }
}

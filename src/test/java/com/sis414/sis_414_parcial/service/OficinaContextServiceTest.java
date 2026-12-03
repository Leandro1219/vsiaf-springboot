package com.sis414.sis_414_parcial.service;

import com.sis414.sis_414_parcial.dto.NuevaOficinaRequest;
import com.sis414.sis_414_parcial.entity.Oficina;
import com.sis414.sis_414_parcial.repository.OficinaRepository;
import com.sis414.sis_414_parcial.repository.UnidadAdminRepository;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OficinaContextServiceTest {
    private final UnidadAdminRepository unidades = mock(UnidadAdminRepository.class);
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);

    private OficinaContextService contexto(String entidad, String unidad) {
        return new OficinaContextService(unidades, jdbc, entidad, unidad, "demo");
    }

    private Oficina oficina(String entidad, String unidad, int codigo) {
        Oficina o = new Oficina();
        o.setEntidadCodigo(entidad);
        o.setUnidadCodigo(unidad);
        o.setCodOfic(codigo);
        o.setNomOfic("PRUEBA");
        return o;
    }

    @Test
    void conservaCerosInicialesYAdmiteUnidadVacia() {
        assertEquals("0025", contexto("0025", "00001").entidadCodigo());
        assertEquals("00001", contexto("0025", "00001").unidadCodigo());
        assertEquals("", contexto("10", "").unidadCodigo());
        assertNull(contexto("10", "").unidadExistenteOpcional());
        verifyNoInteractions(unidades);
    }

    @Test
    void rechazaCodigosFueraDeLongitudDBF() {
        assertThrows(IllegalArgumentException.class, () -> contexto("", ""));
        assertThrows(IllegalArgumentException.class, () -> contexto("12345", ""));
        assertThrows(IllegalArgumentException.class, () -> contexto("10", "123456"));
    }

    @Test
    void altaUtilizaElContextoConfiguradoSinCrearUnidadFicticia() {
        OficinaRepository repo = mock(OficinaRepository.class);
        when(unidades.findAll()).thenReturn(List.of());
        when(repo.mayorCodigo("0025", "00001")).thenReturn(4);
        when(repo.saveAndFlush(any(Oficina.class))).thenAnswer(inv -> inv.getArgument(0));
        var result = new OficinaService(repo, contexto("0025", "00001"))
                .create(new NuevaOficinaRequest("OFICINA DE PRUEBA", "Ficticia"));
        assertEquals("0025", result.entidad());
        assertEquals("00001", result.unidad());
        assertEquals(5, result.codOfic());
        assertEquals(3, result.apiEstado());
        verify(repo).existeNombre("0025", "OFICINA DE PRUEBA");
        verify(repo).saveAndFlush(argThat(o -> o.getUnidad() == null));
        verify(unidades, never()).save(any());
    }

    @Test
    void soloConsultaOficinasDelContextoActivo() {
        OficinaRepository repo = mock(OficinaRepository.class);
        Oficina propia = oficina("0025", "00001", 5);
        Oficina otraEntidad = oficina("10", "00001", 5);
        Oficina otraUnidad = oficina("0025", "00002", 5);
        when(repo.findAll()).thenReturn(List.of(propia, otraEntidad, otraUnidad));
        when(repo.buscarPorCodigo("0025", "00001", 5)).thenReturn(List.of(propia));
        var service = new OficinaService(repo, contexto("0025", "00001"));
        assertEquals(1, service.findAll().size());
        assertEquals("0025", service.findByCodigo(5).entidad());
        assertThrows(ResponseStatusException.class, () -> contexto("0025", "00001").exigirEnContexto(otraUnidad));
    }
}

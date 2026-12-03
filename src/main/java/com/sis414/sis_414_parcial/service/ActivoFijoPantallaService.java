package com.sis414.sis_414_parcial.service;

import com.sis414.sis_414_parcial.dto.ActivoFijoDto;
import com.sis414.sis_414_parcial.dto.ActivoFijoFichaDto;
import com.sis414.sis_414_parcial.dto.CalculoActivoDto;
import com.sis414.sis_414_parcial.dto.DuplicarRequest;
import com.sis414.sis_414_parcial.entity.ActivoFijo;
import com.sis414.sis_414_parcial.entity.Grupo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import com.sis414.sis_414_parcial.dto.AltaActivoRequest;

/** Botones y navegacion de la pantalla ADMINISTRACION DE ACTIVOS FIJOS. */
@Service
public class ActivoFijoPantallaService {

    private final ActivoFijoService activoFijoService;

    private final CalculoActivoService calculos;

    public ActivoFijoPantallaService(ActivoFijoService activoFijoService, CalculoActivoService calculos) {
        this.calculos = calculos;
        this.activoFijoService = activoFijoService;
    }

    @Transactional(readOnly = true)
    public ActivoFijoFichaDto ficha(Long id, Integer dia, Integer mes, Integer ano, BigDecimal ufvInc, BigDecimal ufvCalc) {
        return toFicha(activoFijoService.getOrThrow(id), dia, mes, ano, ufvInc, ufvCalc);
    }

    @Transactional(readOnly = true)
    public ActivoFijoFichaDto primero(Integer dia, Integer mes, Integer ano, BigDecimal ufvInc, BigDecimal ufvCalc) {
        return toFicha(posicion(null, 1), dia, mes, ano, ufvInc, ufvCalc);
    }

    @Transactional(readOnly = true)
    public ActivoFijoFichaDto ultimo(Integer dia, Integer mes, Integer ano, BigDecimal ufvInc, BigDecimal ufvCalc) {
        return toFicha(posicion(null, -1), dia, mes, ano, ufvInc, ufvCalc);
    }

    @Transactional(readOnly = true)
    public ActivoFijoFichaDto siguiente(Long id, Integer dia, Integer mes, Integer ano, BigDecimal ufvInc, BigDecimal ufvCalc) {
        return toFicha(posicion(id, 1), dia, mes, ano, ufvInc, ufvCalc);
    }

    @Transactional(readOnly = true)
    public ActivoFijoFichaDto anterior(Long id, Integer dia, Integer mes, Integer ano, BigDecimal ufvInc, BigDecimal ufvCalc) {
        return toFicha(posicion(id, -1), dia, mes, ano, ufvInc, ufvCalc);
    }

    @Transactional(readOnly = true)
    public List<ActivoFijoDto> buscar(String codigo, String descripcion, Long grupoId, Long oficinaId, Long responsableId) {
        return activoFijoService.ordenados().stream()
                .filter(a -> contiene(a.getCodigo(), codigo))
                .filter(a -> contiene(a.getDescrip(), descripcion))
                .filter(a -> grupoId == null || (a.getGrupo() != null && grupoId.equals(a.getGrupo().getId())))
                .filter(a -> oficinaId == null || (a.getOficina() != null && oficinaId.equals(a.getOficina().getId())))
                .filter(a -> responsableId == null || (a.getResponsable() != null && responsableId.equals(a.getResponsable().getId())))
                .map(activoFijoService::toDto)
                .toList();
    }

    @Transactional
    public ActivoFijoDto duplicar(Long id, DuplicarRequest req) {
        ActivoFijo o = activoFijoService.getOrThrow(id);
        String nuevo = (req != null && req.nuevoCodigo() != null && !req.nuevoCodigo().isBlank())
                ? req.nuevoCodigo().trim() : siguienteCodigo(o);
        return activoFijoService.create(new AltaActivoRequest(nuevo, null, o.getDia(), o.getMes(), o.getAno(),
                o.getDescrip(), o.getGrupo().getId(), o.getAuxiliar() == null ? null : o.getAuxiliar().getId(),
                null, o.getOficina().getId(), o.getResponsable().getId(), o.getEstado().getId(),
                o.getOrganismoFin() == null ? null : o.getOrganismoFin().getId(), o.getCosto(),
                o.getObserv(), null, o.getNroConv()));
    }

    private String siguienteCodigo(ActivoFijo o) {
        String base = o.getCodigo() == null ? "" : o.getCodigo();
        for (int i = 2; i < 1000; i++) {
            String sufijo = "-" + i;
            String c = (base.length() + sufijo.length() > 15 ? base.substring(0, 15 - sufijo.length()) : base) + sufijo;
            boolean usado = activoFijoService.ordenados().stream().anyMatch(x -> c.equals(x.getCodigo()));
            if (!usado) return c;
        }
        throw new ResponseStatusException(HttpStatus.CONFLICT, "No se pudo generar un codigo nuevo");
    }

    private ActivoFijoFichaDto toFicha(ActivoFijo a, Integer dia, Integer mes, Integer ano, BigDecimal ufvInc, BigDecimal ufvCalc) {
        var fecha = calculos.fecha(dia, mes, ano);
        var c = calculos.calcular(a, fecha);
        Grupo g = a.getGrupo();
        return new ActivoFijoFichaDto(
                a.getId(), a.getCodigo(), a.getCodigoSec(),
                a.getDia(), a.getMes(), a.getAno(), calculos.indice(calculos.incorporacion(a)),
                a.getDescrip(),
                g == null ? null : g.getNombre(),
                a.getAuxiliar() == null ? null : a.getAuxiliar().getNomAux(),
                a.getOficina() == null ? null : a.getOficina().getNomOfic(),
                a.getResponsable() == null ? null : a.getResponsable().getNomResp(),
                a.getResponsable() == null ? null : a.getResponsable().getCargo(),
                a.getEstado() == null ? null : a.getEstado().getNomEstado(),
                a.getObserv(), a.getCodRube(),
                a.getOrganismoFin() == null ? null : a.getOrganismoFin().getCodigo(),
                a.getNroConv(),
                g == null ? null : g.getDepreciar(),
                g == null ? null : g.getActualizar(),
                Integer.valueOf(1).equals(a.getApiEstado()) ? "APROBADO" :
                        Integer.valueOf(0).equals(a.getApiEstado()) ? "ELABORADO" : "SIN ESTADO",
                c, calculos.impedimento(a, fecha));
    }

    private static boolean contiene(String valor, String filtro) {
        if (filtro == null || filtro.isBlank()) return true;
        return valor != null && valor.toLowerCase().contains(filtro.toLowerCase());
    }

    private ActivoFijo posicion(Long id, int paso) {
        List<ActivoFijo> filas = activoFijoService.ordenados();
        int i = paso > 0 ? 0 : filas.size() - 1;
        if (id != null) {
            var actual = activoFijoService.getOrThrow(id);
            i = filas.indexOf(actual) + paso;
        }
        if (i < 0 || i >= filas.size())
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay más activos en esa dirección");
        return filas.get(i);
    }
}

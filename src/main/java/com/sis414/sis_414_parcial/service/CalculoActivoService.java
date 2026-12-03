package com.sis414.sis_414_parcial.service;

import com.sis414.sis_414_parcial.dto.CalculoActivoDto;
import com.sis414.sis_414_parcial.dto.FechaCalculoDto;
import com.sis414.sis_414_parcial.entity.ActivoFijo;
import com.sis414.sis_414_parcial.entity.Grupo;
import com.sis414.sis_414_parcial.entity.Mes;
import com.sis414.sis_414_parcial.repository.MesRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

/** Valoración comprobada para un alta ordinaria. Véase INDICES_VSIAF.md. */
@Service
public class CalculoActivoService {

    private final java.util.Map<LocalDate, BigDecimal> indices = new java.util.HashMap<>();
    private final MesRepository mesRepository;

    public CalculoActivoService(MesRepository mesRepository) {
        this.mesRepository = mesRepository;
        try (var reader = new java.io.BufferedReader(new java.io.InputStreamReader(
                new org.springframework.core.io.ClassPathResource("ufv-vsiaf.csv").getInputStream(),
                java.nio.charset.StandardCharsets.UTF_8))) {
            reader.readLine();
            for (String linea; (linea = reader.readLine()) != null;) {
                String[] campos = linea.split(",");
                indices.put(LocalDate.parse(campos[0]), new BigDecimal(campos[1]));
            }
        } catch (java.io.IOException e) { throw new IllegalStateException("Catálogo UFV inaccesible", e); }
    }

    public LocalDate fecha(Integer dia, Integer mes, Integer ano) {
        if (dia == null && mes == null && ano == null) return fechaOperacion();
        if (dia == null || mes == null || ano == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fecha incompleta");
        try {
            return LocalDate.of(ano, mes, dia);
        } catch (DateTimeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fecha de calculo invalida");
        }
    }

    public FechaCalculoDto hoy() {
        return fechaDto(fechaOperacion());
    }

    public FechaCalculoDto fechaDto(LocalDate f) {
        List<Mes> meses = mesRepository.findByMes(f.getMonthValue());
        String nombre = meses.isEmpty()
                ? f.getMonth().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es")).toUpperCase()
                : meses.get(0).getNomMes().toUpperCase(Locale.ROOT);
        return new FechaCalculoDto(f.getDayOfMonth(), f.getMonthValue(), nombre, f.getYear());
    }

    public BigDecimal indice(LocalDate fecha) { return indices.get(fecha); }

    public static LocalDate fechaOperacion() {
        return LocalDate.now(ZoneId.of("America/La_Paz"));
    }

    public LocalDate incorporacion(ActivoFijo a) {
        if (a.getAno() == null || a.getMes() == null || a.getDia() == null) return null;
        try { return LocalDate.of(a.getAno(), a.getMes(), a.getDia()); }
        catch (DateTimeException e) { return null; }
    }

    /** Motivo concreto para los casos que las evidencias de la instalación aún no permiten valorar. */
    public String impedimento(ActivoFijo a, LocalDate fecha) {
        LocalDate alta = incorporacion(a);
        if (alta == null) return "Fecha de incorporación inválida";
        if (indice(alta) == null || indice(fecha) == null) return "Falta una UFV inequívoca para " +
                (indice(alta) == null ? alta : fecha);
        if (!alta.equals(fecha) || fecha.isLeapYear())
            return "La valoración verificada corresponde al día de incorporación en año no bisiesto";
        if (a.getGrupo() == null || !Boolean.TRUE.equals(a.getGrupo().getDepreciar()) ||
                !Boolean.TRUE.equals(a.getGrupo().getActualizar()))
            return "Pendiente de contraste para grupos sin depreciación o actualización";
        if (a.getCosto() == null || a.getCosto().signum() < 0 || a.getVidaUtil() == null || a.getVidaUtil().signum() <= 0)
            return "Falta costo o vida útil válida";
        if (Boolean.TRUE.equals(a.getBrev()) || Boolean.TRUE.equals(a.getBandUfv()) || a.getCostoAnt() != null ||
                a.getAnoAnt() != null || a.getMesAnt() != null || a.getDiaAnt() != null || a.getVutAnt() != null ||
                (a.getBanderas() != null && !a.getBanderas().isBlank() && !"0".equals(a.getBanderas().strip())) ||
                (a.getDepacu() != null && a.getDepacu().signum() != 0))
            return "Pendiente de contraste para bienes con historial o depreciación inicial";
        return null;
    }

    public CalculoActivoDto calcular(ActivoFijo a, LocalDate fecha) {
        var fechaDto = fechaDto(fecha);
        var ufv = indice(fecha);
        var vida = a.getVidaUtil();
        if (impedimento(a, fecha) != null)
            return new CalculoActivoDto(a.getCosto(), a.getDepacu(), null, null, vida, null, null, null,
                    null, null, fechaDto, ufv);
        BigDecimal valor = a.getCosto();
        BigDecimal porcentaje = BigDecimal.valueOf(100).divide(vida, 2, RoundingMode.HALF_UP);
        BigDecimal diaria = valor.divide(vida.multiply(BigDecimal.valueOf(365)), 2, RoundingMode.HALF_UP);
        return new CalculoActivoDto(valor, BigDecimal.ZERO.setScale(2), BigDecimal.ONE.setScale(6), valor, vida,
                1, porcentaje, diaria, diaria, valor.subtract(diaria), fechaDto, ufv);
    }
}

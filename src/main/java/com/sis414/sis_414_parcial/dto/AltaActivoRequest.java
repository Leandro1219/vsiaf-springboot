package com.sis414.sis_414_parcial.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Datos de adquisición. Identifique la oficina por codOfic funcional o por oficinaId interno.")
public record AltaActivoRequest(String codigo, String codigoSec, Integer dia, Integer mes, Integer ano,
        String descrip, Long grupoId, Long auxiliarId, Integer codOfic, Long oficinaId,
        Long responsableId, Long estadoId, Long organismoFinId, BigDecimal costo,
        String observ, String codRube, String nroConv) {}

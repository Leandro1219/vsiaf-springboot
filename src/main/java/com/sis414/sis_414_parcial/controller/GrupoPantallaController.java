package com.sis414.sis_414_parcial.controller;

import com.sis414.sis_414_parcial.dto.AuxiliarDto;
import com.sis414.sis_414_parcial.service.AuxiliarService;
import org.springframework.http.HttpStatus;
import com.sis414.sis_414_parcial.dto.AuxiliarFilaDto;
import com.sis414.sis_414_parcial.dto.GrupoDetalleDto;
import com.sis414.sis_414_parcial.service.GrupoPantallaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/grupos")
@Tag(name = "Grupos y Auxiliares")
public class GrupoPantallaController {

    private final GrupoPantallaService service;

    private final AuxiliarService altas;

    public GrupoPantallaController(GrupoPantallaService service, AuxiliarService altas) {
        this.service = service;
        this.altas = altas;
    }

    public record NuevoAuxiliar(String nomAux) {}

    @PostMapping("/{id}/auxiliares")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar auxiliar por ID interno de grupo",
            description = "Asigna CODAUX de tres dígitos en la unidad configurada. 400: nombre inválido; 404: grupo inexistente; 409: unidad ausente o códigos agotados.")
    public AuxiliarDto crear(@PathVariable Long id, @RequestBody NuevoAuxiliar datos) {
        return altas.create(new AuxiliarDto(null, null, datos.nomAux(), null, null, null, null, id));
    }

    @GetMapping("/{id}/detalle")
    @Operation(summary = "Pantalla GRUPO CONTABLE (grupo + grilla de auxiliares)")
    public GrupoDetalleDto detalle(@PathVariable Long id) {
        return service.detalle(id);
    }

    @GetMapping("/{id}/auxiliares")
    @Operation(summary = "Grilla CODIGO / NOMBRE AUXILIAR del grupo")
    public List<AuxiliarFilaDto> auxiliares(@PathVariable Long id) {
        return service.auxiliares(id);
    }
}

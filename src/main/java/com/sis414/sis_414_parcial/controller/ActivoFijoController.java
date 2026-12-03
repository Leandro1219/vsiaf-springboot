package com.sis414.sis_414_parcial.controller;

import com.sis414.sis_414_parcial.dto.ActivoFijoDto;
import com.sis414.sis_414_parcial.service.ActivoFijoService;
import com.sis414.sis_414_parcial.dto.TransferirRequest;
import com.sis414.sis_414_parcial.dto.AltaActivoRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/activos-fijos")
@Tag(name = "Activos Fijos")
public class ActivoFijoController {

    private final ActivoFijoService service;

    private final com.sis414.sis_414_parcial.service.OficinaContextService contexto;
    public ActivoFijoController(ActivoFijoService service, com.sis414.sis_414_parcial.service.OficinaContextService contexto) {
        this.service = service;
        this.contexto = contexto;
    }

    public record UnidadActual(String codigo, String nombre, String entidad, String usuario, String entidadDescripcion) {}

    @GetMapping("/contexto")
    @Operation(summary = "Unidad administrativa efectiva para la ventana")
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public UnidadActual contexto() {
        var u = service.unidad();
        return new UnidadActual(u.getUnidad(), u.getDescrip(), contexto.entidadCodigo(), contexto.usuarioPrueba(), u.getEntidad().getDescEnt());
    }

    @GetMapping
    @Operation(summary = "Listar por código e ID en la unidad configurada")
    public List<ActivoFijoDto> findAll() {
        return service.findAll();
    }

    public record Disponibilidad(boolean disponible, String mensaje) {}

    @GetMapping("/disponibilidad")
    @Operation(summary = "Consultar disponibilidad de un código C(15) en la entidad y unidad efectivas")
    public Disponibilidad disponibilidad(@RequestParam String codigo) {
        String motivo = service.impedimentoCodigo(codigo);
        return new Disponibilidad(motivo == null, motivo);
    }

    @GetMapping("/{id}")
    @Operation(summary = "ActivoFijo - Obtener por id")
    public ActivoFijoDto findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar un ELABORADO en la unidad configurada")
    public ActivoFijoDto create(@RequestBody AltaActivoRequest dto) {
        return service.create(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "ActivoFijo - Modificar")
    public ActivoFijoDto update(@PathVariable Long id, @RequestBody AltaActivoRequest dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "ActivoFijo - Eliminar")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/{id}/transferir")
    @Operation(summary = "Transferir activo a otra oficina/responsable")
    public ActivoFijoDto transferir(@PathVariable Long id, @RequestBody TransferirRequest req) {
        return service.transferir(id, req);
    }

    @PatchMapping("/{id}/aprobar")
    @Operation(summary = "Aprobar activo (ELABORADO a APROBADO)")
    public ActivoFijoDto aprobar(@PathVariable Long id) {
        return service.aprobar(id);
    }
}

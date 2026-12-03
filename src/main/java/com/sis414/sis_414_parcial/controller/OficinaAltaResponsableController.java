
package com.sis414.sis_414_parcial.controller;

import com.sis414.sis_414_parcial.dto.NuevoResponsableRequest;
import com.sis414.sis_414_parcial.dto.ResponsableDto;
import com.sis414.sis_414_parcial.service.OficinaService;
import com.sis414.sis_414_parcial.service.OficinaContextService;
import com.sis414.sis_414_parcial.service.ResponsableService;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Oficinas y Responsables")
@RequestMapping("/api/oficinas/{codOfic}/responsables")
public class OficinaAltaResponsableController {

    private final OficinaService oficinas;
    private final ResponsableService responsables;
    private final OficinaContextService contexto;

    public OficinaAltaResponsableController(
            OficinaService oficinas,
            ResponsableService responsables,
            OficinaContextService contexto) {

        this.oficinas = oficinas;
        this.responsables = responsables;
        this.contexto = contexto;
    }

    public record DatosResponsable(
            String nomResp,
            String cargo,
            String observ,
            String ci,
            Long departamentoExpId
    ) {}

    @PostMapping
    @Operation(summary = "RESPONSABLE - Registrar por codigo de oficina (POST)")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponsableDto crear(
            @PathVariable Integer codOfic,
            @RequestBody DatosResponsable datos) {

        Long oficinaId = oficinas.getPorCodigo(codOfic).getId();

        return responsables.create(
                new NuevoResponsableRequest(
                        datos.nomResp(),
                        datos.cargo(),
                        datos.observ(),
                        datos.ci(),
                        oficinaId,
                        datos.departamentoExpId(),
                        contexto.usuarioPrueba()
                )
        );
    }
}

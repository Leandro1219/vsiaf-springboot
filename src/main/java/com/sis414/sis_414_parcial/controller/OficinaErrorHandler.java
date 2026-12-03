package com.sis414.sis_414_parcial.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/** Errores mostrados en la ventana de Oficinas y Responsables. */
@RestControllerAdvice(assignableTypes = {OficinaController.class, OficinaPantallaController.class,
        OficinaAltaResponsableController.class, ResponsablePantallaController.class, ResponsableController.class,
        ActivoFijoController.class, ActivoFijoPantallaController.class, GrupoPantallaController.class, AuxiliarController.class})
public class OficinaErrorHandler {
    @ExceptionHandler(com.sis414.sis_414_parcial.service.ActivoFijoService.CampoInvalido.class)
    public ResponseEntity<Map<String, Object>> campo(com.sis414.sis_414_parcial.service.ActivoFijoService.CampoInvalido e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("status", e.getStatusCode().value(),
                "campo", e.campo, "mensaje", e.getReason()));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> manejarRespuesta(ResponseStatusException error) {
        int codigo = error.getStatusCode().value();
        return ResponseEntity.status(error.getStatusCode()).body(Map.of(
                "status", codigo,
                "mensaje", error.getReason() == null ? "Solicitud no valida" : error.getReason()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> manejarIntegridad(DataIntegrityViolationException error) {
        if (error.getMostSpecificCause() instanceof org.postgresql.util.PSQLException pg
                && "23505".equals(pg.getSQLState()) && pg.getServerErrorMessage() != null
                && ("uq_activo_unidad_codigo".equals(pg.getServerErrorMessage().getConstraint())
                    || "uq_activo_unidad_codigo_fox".equals(pg.getServerErrorMessage().getConstraint()))) {
            return ResponseEntity.status(409).body(Map.of("status",409,"campo","codigo",
                    "mensaje","El codigo introducido ya existe, ingrese uno que no exista"));
        }
        return ResponseEntity.status(409).body(Map.of(
                "status", 409,
                "mensaje", "La operacion contradice una restriccion de la base de datos"));
    }
}

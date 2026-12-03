package com.sis414.sis_414_parcial.controller;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.*;
@RestController
public class SaludController {
    @Hidden
    @GetMapping("/health")
    public String salud() { return "OK"; }
}

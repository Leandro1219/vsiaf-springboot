package com.sis414.sis_414_parcial.controller;

import com.sis414.sis_414_parcial.config.SesionesWeb;
import com.sis414.sis_414_parcial.dto.LoginRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Iniciar sesión")
public class AuthController {
    private final AuthenticationManager autenticacion;
    private final SesionesWeb sesiones;
    public AuthController(AuthenticationManager autenticacion, SesionesWeb sesiones) {
        this.autenticacion = autenticacion;
        this.sesiones = sesiones;
    }
    public record Acceso(String token, String usuario) {}

    @SecurityRequirements
    @PostMapping("/login")
    public ResponseEntity<Acceso> login(@RequestBody LoginRequest datos) {
        if (datos.usuario() == null || datos.psw() == null || datos.psw().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        try {
            var usuario = autenticacion.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(datos.usuario(), datos.psw()));
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Acceso(sesiones.emitir(usuario), usuario.getName()));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(BearerTokenAuthentication usuario) { sesiones.cerrar(usuario.getToken().getTokenValue()); }
}

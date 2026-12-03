package com.sis414.sis_414_parcial.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.BadOpaqueTokenException;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;
import org.springframework.stereotype.Component;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;

@Component
public class SesionesWeb implements OpaqueTokenIntrospector {
    private final SecureRandom random = new SecureRandom();
    private final Cache<String, OAuth2AuthenticatedPrincipal> sesiones;
    public SesionesWeb(@Value("${vsiaf.web.duracion:PT30M}") Duration duracion) {
        if (duracion.isZero() || duracion.isNegative() || duracion.compareTo(Duration.ofHours(8)) > 0)
            throw new IllegalArgumentException("Duración de sesión fuera de rango");
        sesiones = Caffeine.newBuilder().maximumSize(1024).expireAfterWrite(duracion).build();
    }
    public String emitir(Authentication usuario) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sesiones.put(token, new DefaultOAuth2AuthenticatedPrincipal(usuario.getName(),
                Map.of("sub", usuario.getName()), java.util.List.copyOf(usuario.getAuthorities())));
        return token;
    }
    public OAuth2AuthenticatedPrincipal introspect(String token) {
        var usuario = sesiones.getIfPresent(token);
        if (usuario == null) throw new BadOpaqueTokenException("Sesión caducada o cerrada");
        return usuario;
    }
    public void cerrar(String token) { sesiones.invalidate(token); }
}

package com.sis414.sis_414_parcial.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.net.URI;
import java.util.Arrays;

/** Permite conectar Angular con Oficina sin abrir CORS para los demas modulos. */
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    private final String[] origenes;

    public CorsConfig(@Value("${vsiaf.cors.allowed-origins}") String configuracion) {
        this.origenes = Arrays.stream(configuracion.split(","))
                .map(String::strip).filter(s -> !s.isEmpty()).distinct().toArray(String[]::new);
        for (String origen : origenes) {
            URI uri = URI.create(origen);
            if (!("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                    || uri.getHost() == null || uri.getUserInfo() != null
                    || !uri.getRawPath().isEmpty() || uri.getRawQuery() != null
                    || uri.getRawFragment() != null || origen.contains("*")) {
                throw new IllegalArgumentException("CORS requiere origenes HTTP(S) exactos, sin ruta ni comodin: " + origen);
            }
        }
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        if (origenes.length == 0) return; // sin CORS si se configura una lista vacia
        permitir(registry, "/api/oficinas/**", "GET", "POST", "PUT", "PATCH", "OPTIONS");
        permitir(registry, "/api/departamentos/**", "GET", "OPTIONS");
        permitir(registry, "/api/responsables/{id}", "GET", "PUT", "DELETE", "OPTIONS");
        permitir(registry, "/api/auxiliares/{id}", "PUT", "DELETE", "OPTIONS");
        permitir(registry, "/api/activos-fijos/{id}/aprobar", "PATCH", "OPTIONS");
        permitir(registry, "/api/responsables/{id}/activar", "PATCH", "OPTIONS");
        permitir(registry, "/api/responsables/{id}/inactivar", "PATCH", "OPTIONS");
        permitir(registry, "/api/grupos/{id}/auxiliares", "GET", "POST", "OPTIONS");
        permitir(registry, "/api/grupos/**", "GET", "OPTIONS");
        permitir(registry, "/api/activos-fijos", "GET", "POST", "OPTIONS");
        permitir(registry, "/api/activos-fijos/**", "GET", "OPTIONS");
        permitir(registry, "/api/estados", "GET", "OPTIONS");
        permitir(registry, "/api/organismos-financiadores", "GET", "OPTIONS");
        permitir(registry, "/api/auth/logout", "POST", "OPTIONS");
        permitir(registry, "/api/auth/login", "POST", "OPTIONS");
    }

    private void permitir(CorsRegistry registry, String ruta, String... metodos) {
        registry.addMapping(ruta)
                .allowedOrigins(origenes)
                .allowedMethods(metodos)
                .allowedHeaders("Content-Type", "Accept", "Authorization")
                .allowCredentials(false)
                .maxAge(3600);
    }
}

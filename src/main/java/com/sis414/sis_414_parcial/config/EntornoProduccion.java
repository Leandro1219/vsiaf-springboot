package com.sis414.sis_414_parcial.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

@Configuration
@Profile("prod")
public class EntornoProduccion {
    public EntornoProduccion(Environment env) {
        if (env.acceptsProfiles(Profiles.of("demo")))
            throw new IllegalArgumentException("Los perfiles demo y prod son incompatibles");
        for (String nombre : new String[]{"DB_URL", "DB_USERNAME", "DB_PASSWORD", "PORT",
                "VSIAF_ENTIDAD_CODIGO", "VSIAF_UNIDAD_CODIGO", "VSIAF_USUARIO", "VSIAF_CORS_ALLOWED_ORIGINS",
                "VSIAF_WEB_USERNAME", "VSIAF_WEB_PASSWORD_HASH"}) {
            if (env.getRequiredProperty(nombre).isBlank())
                throw new IllegalArgumentException("Variable de producción vacía: " + nombre);
        }
    }
}

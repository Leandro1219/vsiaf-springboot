package com.sis414.sis_414_parcial.config;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SeguridadWeb {
    @Bean
    AuthenticationManager autenticacion(@Value("${vsiaf.web.usuario}") String nombre,
                                        @Value("${vsiaf.web.hash}") String hash) {
        if (nombre.isBlank() || !hash.matches("\\$2[aby]\\$(1[0-6])\\$[./A-Za-z0-9]{53}"))
            throw new IllegalArgumentException("Configure la cuenta web y un hash BCrypt de coste 10 a 16");
        var cuenta = User.withUsername(nombre).password(hash).roles("DEFENSA").build();
        var proveedor = new DaoAuthenticationProvider();
        proveedor.setUserDetailsService(new InMemoryUserDetailsManager(cuenta));
        proveedor.setPasswordEncoder(new BCryptPasswordEncoder());
        return new ProviderManager(proveedor);
    }

    @Bean
    SecurityFilterChain rutas(HttpSecurity http, SesionesWeb sesiones) throws Exception {
        String oficinas = "/api/oficinas", responsables = "/api/responsables/{id}", grupos = "/api/grupos",
               activos = "/api/activos-fijos", auxiliares = "/api/auxiliares/{id}";
        return http.cors(Customizer.withDefaults())
                // La única credencial de sesión es un Bearer explícito. No se aceptan cookies ni Basic.
                .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(c -> c.disable())
                .authorizeHttpRequests(a -> a.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                    .requestMatchers(HttpMethod.GET, "/health", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                    .requestMatchers(HttpMethod.GET, oficinas, oficinas+"/{id}", oficinas+"/{id}/detalle",
                        oficinas+"/{id}/responsables", responsables, "/api/departamentos", grupos, grupos+"/{id}/detalle",
                        grupos+"/{id}/auxiliares", activos, activos+"/contexto", activos+"/disponibilidad", activos+"/hoy",
                        activos+"/ufv", activos+"/{id}/ficha", "/api/estados", "/api/organismos-financiadores").hasRole("DEFENSA")
                    .requestMatchers(HttpMethod.POST, "/api/auth/logout", oficinas, oficinas+"/{id}/responsables",
                        grupos+"/{id}/auxiliares", activos).hasRole("DEFENSA")
                    .requestMatchers(HttpMethod.PUT, oficinas+"/{id}", responsables, auxiliares).hasRole("DEFENSA")
                    .requestMatchers(HttpMethod.DELETE, responsables, auxiliares).hasRole("DEFENSA")
                    .requestMatchers(HttpMethod.PATCH, oficinas+"/{id}/activar", oficinas+"/{id}/inactivar",
                        responsables+"/activar", responsables+"/inactivar", activos+"/{id}/aprobar").hasRole("DEFENSA")
                    .anyRequest().denyAll())
                .oauth2ResourceServer(r -> r.opaqueToken(o -> o.introspector(sesiones))).build();
    }
}

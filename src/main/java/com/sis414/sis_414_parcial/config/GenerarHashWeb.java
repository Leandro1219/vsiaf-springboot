package com.sis414.sis_414_parcial.config;

import java.util.Arrays;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** Utilidad local de aprovisionamiento. No se ejecuta al iniciar el servidor. */
public final class GenerarHashWeb {
    public static void main(String[] args) {
        var consola = System.console();
        if (consola == null) throw new IllegalStateException("Abra una terminal interactiva");
        char[] clave = consola.readPassword("Contraseña web (entrada oculta): ");
        try {
            String valor = new String(clave);
            if (valor.length() < 12 || valor.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
                throw new IllegalArgumentException("Use al menos 12 caracteres y un máximo de 72 bytes UTF-8");
            consola.printf("%s%n", new BCryptPasswordEncoder(12).encode(valor));
        } finally { Arrays.fill(clave, '\0'); }
    }
}

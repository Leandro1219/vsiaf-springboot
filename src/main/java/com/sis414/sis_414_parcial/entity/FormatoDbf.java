package com.sis414.sis_414_parcial.entity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.Charset;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Límites físicos de los registros FoxPro antes de escribir en PostgreSQL. */
final class FormatoDbf {
    private static final Charset ANSI = Charset.forName("windows-1252");
    private static final Charset OEM = Charset.forName("IBM850");

    private FormatoDbf() {}

    static void texto(String campo, String valor, int ancho, boolean oem) {
        if (valor == null) return;
        Charset pagina = oem ? OEM : ANSI;
        if (!pagina.newEncoder().canEncode(valor) || (ancho > 0 && valor.getBytes(pagina).length > ancho))
            throw invalido(campo);
    }

    static void numero(String campo, Number valor, int ancho, int escala) {
        if (valor == null) return;
        try {
            String texto = new BigDecimal(valor.toString()).setScale(escala, RoundingMode.UNNECESSARY).toPlainString();
            if (texto.length() > ancho) throw invalido(campo);
        } catch (ArithmeticException e) { throw invalido(campo); }
    }

    static void fecha(String campo, LocalDate valor) {
        if (valor != null && (valor.getYear() < 1 || valor.getYear() > 9999)) throw invalido(campo);
    }

    private static ResponseStatusException invalido(String campo) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "El valor de " + campo + " excede el formato o codificación del DBF");
    }
}

package com.sis414.sis_414_parcial.service;

import com.sis414.sis_414_parcial.dto.AuxiliarDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

/** Dos transacciones con commit real. Ejecutar solo sobre una base de pruebas dedicada. */
@SpringBootTest(properties={"spring.jpa.hibernate.ddl-auto=none","spring.sql.init.mode=never"})
@EnabledIfEnvironmentVariable(named="VSIAF_TEST_CONCURRENCIA",matches="1")
class AuxiliarConcurrentePostgresTest {
    @Autowired AuxiliarService servicio;
    @Autowired JdbcTemplate db;

    @Test void dosAltasDelMismoGrupoRecibenCodigosDistintos() throws Exception {
        assertTrue(db.queryForObject("select current_database()",String.class).startsWith("vsiaf_prueba_"));
        long grupo=db.queryForObject("insert into grupo(cod_cont,nombre) values (98,'PRUEBA CONCURRENCIA') returning id",Long.class);
        var inicio=new CountDownLatch(1);
        var preparadas=new CountDownLatch(2);
        Callable<Integer> crear = () -> {
            preparadas.countDown();
            assertTrue(inicio.await(10,TimeUnit.SECONDS));
            return servicio.create(new AuxiliarDto(null,null,"MISMO NOMBRE",null,null,null,null,grupo)).codAux();
        };
        try (var pool=Executors.newFixedThreadPool(2)) {
            var primera=pool.submit(crear);
            var segunda=pool.submit(crear);
            assertTrue(preparadas.await(10,TimeUnit.SECONDS));
            inicio.countDown();
            assertEquals(Set.of(1,2),Set.of(primera.get(20,TimeUnit.SECONDS),segunda.get(20,TimeUnit.SECONDS)));
            assertEquals(2,db.queryForObject("select count(*) from auxiliar where grupo_id=?",Integer.class,grupo));
        } finally {
            db.update("delete from auxiliar where grupo_id=?",grupo);
            db.update("delete from grupo where id=?",grupo);
        }
    }
}

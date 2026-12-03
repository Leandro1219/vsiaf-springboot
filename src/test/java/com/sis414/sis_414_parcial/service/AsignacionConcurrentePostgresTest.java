package com.sis414.sis_414_parcial.service;

import com.sis414.sis_414_parcial.dto.AltaActivoRequest;
import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={"spring.jpa.hibernate.ddl-auto=none","spring.sql.init.mode=never"})
@EnabledIfEnvironmentVariable(named="VSIAF_TEST_CONCURRENCIA",matches="1")
class AsignacionConcurrentePostgresTest {
    @Autowired JdbcTemplate db;
    @Autowired TransactionTemplate tx;
    @Autowired ActivoFijoService activos;
    @Autowired OficinaResponsablePantallaService estados;

    long id(String sql,Object... args) { return db.queryForObject(sql,Long.class,args); }

    @ParameterizedTest
    @CsvSource({"false,true","false,false","true,true","true,false"})
    void lasOperacionesEsperanLaMismaFila(boolean aprobacion, boolean activoPrimero) throws Exception {
        assertTrue(db.queryForObject("select current_database()",String.class).startsWith("vsiaf_prueba_"));
        long unidad=activos.unidad().getId();
        long grupo=id("select id from grupo where cod_cont=1");
        long estado=id("select id from estado where cod_estado=1");
        long oficina=id("insert into oficina(entidad,unidad,cod_ofic,api_estado) values ('143','SIS',9901,1) returning id");
        long resp=id("insert into responsable(oficina_id,cod_resp,api_estado) values (?,1,1) returning id",oficina);
        long aux=id("insert into auxiliar(grupo_id,unidad_id,cod_aux,nom_aux) values (?,?,995,'Temporal') returning id",grupo,unidad);
        var alta=new AltaActivoRequest("FILA-BLOQUEADA",null,2,12,2026,"Prueba de concurrencia",
                grupo,aux,9901,null,resp,estado,null,BigDecimal.TEN,null,null,null);
        Long elaborado = aprobacion ? activos.create(alta).id() : null;
        Runnable operarActivo = () -> {
            if (elaborado == null) { activos.create(alta); return; }
            try (var fecha = org.mockito.Mockito.mockStatic(CalculoActivoService.class, org.mockito.Mockito.CALLS_REAL_METHODS)) {
                fecha.when(CalculoActivoService::fechaOperacion).thenReturn(java.time.LocalDate.of(2026,12,2));
                activos.aprobar(elaborado);
            }
        };
        Runnable inactivar=()->estados.cambiarEstadoResponsable(resp,9901,3);
        var liberar=new CountDownLatch(1);
        var preparada=new CompletableFuture<Boolean>();
        var segundoPid=new CompletableFuture<Integer>();
        try (var pool=Executors.newFixedThreadPool(2)) {
            var primera=pool.submit(()->tx.executeWithoutResult(t->{
                (activoPrimero ? operarActivo : inactivar).run();
                preparada.complete(true);
                try { assertTrue(liberar.await(10,TimeUnit.SECONDS)); }
                catch (InterruptedException e) { throw new IllegalStateException(e); }
            }));
            try {
                preparada.get(5,TimeUnit.SECONDS);
                var segunda=pool.submit(()->{
                    try {
                        tx.executeWithoutResult(t->{
                    segundoPid.complete(db.queryForObject("select pg_backend_pid()",Integer.class));
                    (activoPrimero ? inactivar : operarActivo).run();
                        });
                        return 200;
                    } catch (ResponseStatusException e) { return e.getStatusCode().value(); }
                });
                int pid=segundoPid.get(5,TimeUnit.SECONDS);
                boolean bloqueada=false;
                for (int intento=0; intento<100 && !bloqueada; intento++) {
                    bloqueada=db.queryForObject("select cardinality(pg_blocking_pids(?))>0",Boolean.class,pid);
                    if (!bloqueada) Thread.sleep(20);
                }
                assertTrue(bloqueada);
                liberar.countDown();
                primera.get(5,TimeUnit.SECONDS);
                int esperado = aprobacion ? (activoPrimero ? 409 : 200) : (activoPrimero ? 200 : 400);
                assertEquals(esperado,segunda.get(5,TimeUnit.SECONDS));
                assertEquals(aprobacion || activoPrimero ? 1 : 0,id("select count(*) from activo_fijo where responsable_id=?",resp));
                assertEquals(aprobacion && activoPrimero ? 1 : 3,id("select api_estado from responsable where id=?",resp));
            } finally { liberar.countDown(); }
        } finally {
            db.update("delete from activo_fijo where responsable_id=?",resp);
            db.update("delete from responsable where id=?",resp);
            db.update("delete from oficina where id=?",oficina);
            db.update("delete from auxiliar where id=?",aux);
        }
    }
}

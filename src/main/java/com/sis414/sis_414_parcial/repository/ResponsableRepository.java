package com.sis414.sis_414_parcial.repository;

import com.sis414.sis_414_parcial.entity.Responsable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResponsableRepository extends JpaRepository<Responsable, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Responsable r where r.id = :id")
    java.util.Optional<Responsable> bloquear(@Param("id") Long id);

    List<Responsable> findByOficinaIdOrderByCodRespAscIdAsc(Long oficinaId);

    @Query("select coalesce(max(r.codResp), 0) from Responsable r where r.oficina.id = :id")
    int mayorCodigoEnOficina(@Param("id") Long oficinaId);
}

package com.sis414.sis_414_parcial.repository;

import com.sis414.sis_414_parcial.entity.ActivoFijo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ActivoFijoRepository extends JpaRepository<ActivoFijo, Long> {
    java.util.List<ActivoFijo> findByUnidadIdOrderByCodigoAscIdAsc(Long unidadId);
    Optional<ActivoFijo> findByUnidadIdAndCodigo(Long unidadId, String codigo);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select a from ActivoFijo a where a.id = :id and a.unidad.id = :unidad")
    Optional<ActivoFijo> bloquear(@org.springframework.data.repository.query.Param("id") Long id,
                                  @org.springframework.data.repository.query.Param("unidad") Long unidad);
    @org.springframework.data.jpa.repository.Query("select count(a) > 0 from ActivoFijo a where a.unidad.id = :unidad and upper(trim(a.codigo)) = :codigo and (:actual is null or a.id <> :actual)")
    boolean codigoUsado(@org.springframework.data.repository.query.Param("unidad") Long unidad,
                        @org.springframework.data.repository.query.Param("codigo") String codigo,
                        @org.springframework.data.repository.query.Param("actual") Long actual);

    @org.springframework.data.jpa.repository.Query("select count(b) > 0 from BajaActivo b where b.unidad.id=:unidad and upper(trim(b.codigo))=:codigo")
    boolean codigoEnBajas(@org.springframework.data.repository.query.Param("unidad") Long unidad,
                          @org.springframework.data.repository.query.Param("codigo") String codigo);
    @org.springframework.data.jpa.repository.Query("""
        select count(a) > 0 from ActivoFijo a
        where a.responsable.id = :responsable and a.oficina.id = :oficina and a.apiEstado = 1
          and a.unidad.entidad.codigo = :entidad and a.unidad.unidad = :unidad
        """)
    boolean tieneAprobados(long responsable, long oficina, String entidad, String unidad);
    boolean existsByOficinaId(Long oficinaId);

    Optional<ActivoFijo> findFirstByOrderByIdAsc();
    Optional<ActivoFijo> findFirstByOrderByIdDesc();
    Optional<ActivoFijo> findFirstByIdGreaterThanOrderByIdAsc(Long id);
    Optional<ActivoFijo> findFirstByIdLessThanOrderByIdDesc(Long id);
}

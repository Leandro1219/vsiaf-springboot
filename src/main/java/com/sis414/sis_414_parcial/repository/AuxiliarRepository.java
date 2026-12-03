package com.sis414.sis_414_parcial.repository;

import com.sis414.sis_414_parcial.entity.Auxiliar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

@Repository
public interface AuxiliarRepository extends JpaRepository<Auxiliar, Long> {
    List<Auxiliar> findByGrupoIdAndUnidadIdOrderByCodAuxAscIdAsc(Long grupoId, Long unidadId);
    List<Auxiliar> findByUnidadIdOrderByCodAuxAscIdAsc(Long unidadId);

    @Query("select coalesce(max(a.codAux), 0) from Auxiliar a where a.grupo.id = :grupo and a.unidad.id = :unidad")
    int mayorCodigo(@Param("grupo") Long grupo, @Param("unidad") Long unidad);
}

package com.sis414.sis_414_parcial.service;

import com.sis414.sis_414_parcial.dto.AuxiliarFilaDto;
import com.sis414.sis_414_parcial.dto.GrupoDetalleDto;
import com.sis414.sis_414_parcial.entity.Grupo;
import com.sis414.sis_414_parcial.entity.UnidadAdmin;
import com.sis414.sis_414_parcial.repository.AuxiliarRepository;
import com.sis414.sis_414_parcial.repository.GrupoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Pantalla GRUPO CONTABLE. */
@Service
public class GrupoPantallaService {

    private final OficinaContextService contexto;
    private final GrupoRepository grupoRepository;
    private final AuxiliarRepository auxiliarRepository;

    public GrupoPantallaService(GrupoRepository grupoRepository, AuxiliarRepository auxiliarRepository, OficinaContextService contexto) {
        this.contexto = contexto;
        this.grupoRepository = grupoRepository;
        this.auxiliarRepository = auxiliarRepository;
    }

    @Transactional(readOnly = true)
    public GrupoDetalleDto detalle(Long id) {
        Grupo g = grupoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Grupo no encontrado: " + id));
        var unidad = contexto.unidadExistenteOpcional();
        return new GrupoDetalleDto(g.getId(), g.getCodCont(), g.getNombre(), g.getVidaUtil(), g.getObserv(),
                g.getDepreciar(), g.getActualizar(), filas(id, unidad),
                contexto.unidadCodigo(), unidad == null ? null : unidad.getDescrip());
    }

    @Transactional(readOnly = true)
    public List<AuxiliarFilaDto> auxiliares(Long grupoId) {
        if (!grupoRepository.existsById(grupoId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Grupo no encontrado");
        return filas(grupoId, contexto.unidadExistenteOpcional());
    }

    private List<AuxiliarFilaDto> filas(Long grupoId, UnidadAdmin unidad) {
        if (unidad == null) return List.of();
        return auxiliarRepository.findByGrupoIdAndUnidadIdOrderByCodAuxAscIdAsc(grupoId, unidad.getId()).stream()
                .map(a -> new AuxiliarFilaDto(a.getId(), a.getCodAux(), a.getNomAux()))
                .toList();
    }
}

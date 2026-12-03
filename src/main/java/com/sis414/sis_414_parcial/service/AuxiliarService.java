package com.sis414.sis_414_parcial.service;

import com.sis414.sis_414_parcial.dto.AuxiliarDto;
import com.sis414.sis_414_parcial.entity.Auxiliar;
import com.sis414.sis_414_parcial.repository.AuxiliarRepository;
import com.sis414.sis_414_parcial.repository.GrupoRepository;
import com.sis414.sis_414_parcial.entity.UnidadAdmin;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AuxiliarService {

    private final AuxiliarRepository repository;
    private final GrupoRepository grupoRepository;
    private final OficinaContextService contexto;

    public AuxiliarService(AuxiliarRepository repository, GrupoRepository grupoRepository, OficinaContextService contexto) {
        this.repository = repository;
        this.grupoRepository = grupoRepository;
        this.contexto = contexto;
    }

    @Transactional(readOnly = true)
    public List<AuxiliarDto> findAll() {
        var unidad = contexto.unidadExistenteOpcional();
        if (unidad == null) return List.of();
        return repository.findByUnidadIdOrderByCodAuxAscIdAsc(unidad.getId()).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public AuxiliarDto findById(Long id) {
        return toDto(getOrThrow(id));
    }

    @Transactional
    public AuxiliarDto create(AuxiliarDto dto) {
        if (dto.grupoId() == null) throw error(HttpStatus.BAD_REQUEST, "Seleccione un grupo");
        var grupo = grupoRepository.bloquear(dto.grupoId()).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Grupo no encontrado"));
        var unidad = unidadActual();
        if (dto.unidadId() != null && !unidad.getId().equals(dto.unidadId())) {
            throw error(HttpStatus.BAD_REQUEST, "La unidad indicada no corresponde al contexto");
        }
        int mayor = repository.mayorCodigo(grupo.getId(), unidad.getId());
        if (mayor >= 999) throw error(HttpStatus.CONFLICT, "CODAUX agotado para el grupo en esta unidad");
        Auxiliar entity = new Auxiliar();
        entity.setGrupo(grupo);
        entity.setUnidad(unidad);
        entity.setCodAux(mayor + 1);
        apply(dto, entity);
        return toDto(repository.save(entity));
    }

    @Transactional
    public AuxiliarDto update(Long id, AuxiliarDto dto) {
        Auxiliar entity = getOrThrow(id);
        if ((!entity.getGrupo().getId().equals(dto.grupoId()))
                || (dto.unidadId() != null && !entity.getUnidad().getId().equals(dto.unidadId()))
                || (dto.codAux() != null && !dto.codAux().equals(entity.getCodAux()))) {
            throw error(HttpStatus.BAD_REQUEST, "El grupo, la unidad y CODAUX son inmutables");
        }
        apply(dto, entity);
        return toDto(repository.save(entity));
    }

    @Transactional
    public void delete(Long id, Long grupoId) {
        var auxiliar = getOrThrow(id);
        if (!auxiliar.getGrupo().getId().equals(grupoId))
            throw error(HttpStatus.NOT_FOUND, "El auxiliar pertenece a otro grupo");
        try {
            repository.delete(auxiliar);
            repository.flush();
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El auxiliar tiene referencias en activos o en el historial", e);
        }
    }

    public Auxiliar getOrThrow(Long id) {
        var unidad = unidadActual();
        return repository.findById(id).filter(a -> a.getUnidad().getId().equals(unidad.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Auxiliar no encontrado: " + id));
    }

    public AuxiliarDto toDto(Auxiliar e) {
        return new AuxiliarDto(
                e.getId(),
                e.getCodAux(),
                e.getNomAux(),
                e.getObserv(),
                e.getFeult(),
                e.getUsuar(),
                e.getUnidad() == null ? null : e.getUnidad().getId(),
                e.getGrupo() == null ? null : e.getGrupo().getId()
        );
    }

    private void apply(AuxiliarDto dto, Auxiliar e) {
        String nombre = dto.nomAux() == null ? "" : dto.nomAux().strip();
        if (nombre.isEmpty() || nombre.codePointCount(0, nombre.length()) > 50) {
            throw error(HttpStatus.BAD_REQUEST, "El nombre del auxiliar es obligatorio y admite hasta 50 caracteres");
        }
        e.setNomAux(nombre);
        if (dto.observ() != null) e.setObserv(dto.observ());
        e.setFeult(LocalDate.now());
        e.setUsuar(contexto.usuarioPrueba());
    }

    private UnidadAdmin unidadActual() {
        var unidad = contexto.unidadExistenteOpcional();
        if (unidad == null) throw error(HttpStatus.CONFLICT, "Falta la unidad administrativa del contexto configurado");
        return unidad;
    }

    private static ResponseStatusException error(HttpStatus estado, String mensaje) {
        return new ResponseStatusException(estado, mensaje);
    }
}

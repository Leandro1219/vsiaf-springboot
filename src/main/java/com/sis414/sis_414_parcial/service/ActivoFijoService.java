package com.sis414.sis_414_parcial.service;

import com.sis414.sis_414_parcial.dto.ActivoFijoDto;
import com.sis414.sis_414_parcial.dto.AltaActivoRequest;
import com.sis414.sis_414_parcial.entity.ActivoFijo;
import com.sis414.sis_414_parcial.entity.Oficina;
import com.sis414.sis_414_parcial.entity.Responsable;
import com.sis414.sis_414_parcial.entity.UnidadAdmin;
import java.math.BigDecimal;
import java.time.DateTimeException;
import org.springframework.data.jpa.repository.JpaRepository;
import com.sis414.sis_414_parcial.repository.ActivoFijoRepository;
import com.sis414.sis_414_parcial.repository.AuxiliarRepository;
import com.sis414.sis_414_parcial.repository.EstadoRepository;
import com.sis414.sis_414_parcial.repository.GrupoRepository;
import com.sis414.sis_414_parcial.repository.OficinaRepository;
import com.sis414.sis_414_parcial.repository.OrganismoFinRepository;
import com.sis414.sis_414_parcial.repository.ResponsableRepository;
import com.sis414.sis_414_parcial.repository.TransferenciaRepository;
import com.sis414.sis_414_parcial.dto.TransferirRequest;
import com.sis414.sis_414_parcial.entity.Transferencia;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ActivoFijoService {

    private final ActivoFijoRepository repository;
    private final AuxiliarRepository auxiliarRepository;
    private final EstadoRepository estadoRepository;
    private final GrupoRepository grupoRepository;
    private final OficinaRepository oficinaRepository;
    private final OrganismoFinRepository organismoFinRepository;
    private final ResponsableRepository responsableRepository;
    private final OficinaContextService contexto;
    private final OficinaService oficinas;
    private final CalculoActivoService calculos;
    private final TransferenciaRepository transferenciaRepository;

    public ActivoFijoService(ActivoFijoRepository repository, AuxiliarRepository auxiliarRepository, EstadoRepository estadoRepository, GrupoRepository grupoRepository, OficinaRepository oficinaRepository, OrganismoFinRepository organismoFinRepository, ResponsableRepository responsableRepository, OficinaContextService contexto, OficinaService oficinas, TransferenciaRepository transferenciaRepository, CalculoActivoService calculos) {
        this.calculos = calculos;
        this.repository = repository;
        this.auxiliarRepository = auxiliarRepository;
        this.estadoRepository = estadoRepository;
        this.grupoRepository = grupoRepository;
        this.oficinaRepository = oficinaRepository;
        this.organismoFinRepository = organismoFinRepository;
        this.responsableRepository = responsableRepository;
        this.contexto = contexto;
        this.oficinas = oficinas;
        this.transferenciaRepository = transferenciaRepository;
    }

    @Transactional(readOnly = true)
    public List<ActivoFijoDto> findAll() {
        return ordenados().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ActivoFijoDto findById(Long id) {
        return toDto(getOrThrow(id));
    }

    @Transactional
    public ActivoFijoDto create(AltaActivoRequest dto) {
        ActivoFijo entity = new ActivoFijo();
        entity.setUnidad(unidad());
        entity.setApiEstado(0);
        entity.setDepacu(new BigDecimal("0.00"));
        entity.setBandUfv(false);
        entity.setBrev(false);
        entity.setBanderas("0");
        apply(dto, entity);
        return toDto(repository.saveAndFlush(entity));
    }

    @Transactional
    public ActivoFijoDto update(Long id, AltaActivoRequest dto) {
        ActivoFijo entity = repository.bloquear(id, unidad().getId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Activo no encontrado"));
        if (!Integer.valueOf(0).equals(entity.getApiEstado()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se puede modificar un elaborado");
        if (!java.util.Objects.equals(entity.getCodigo(), dto.codigo()))
            throw invalido("El código del bien registrado se conserva");
        apply(dto, entity);
        return toDto(repository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getOrThrow(id));
    }

    public ActivoFijo getOrThrow(Long id) {
        return repository.findById(id).filter(a -> a.getUnidad().getId().equals(unidad().getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ActivoFijo no encontrado: " + id));
    }

    public ActivoFijoDto toDto(ActivoFijo e) {
        return new ActivoFijoDto(
                e.getId(),
                e.getCodigo(),
                e.getVidaUtil(),
                e.getDescrip(),
                e.getCosto(),
                e.getDepacu(),
                e.getMes(),
                e.getAno(),
                e.getBrev(),
                e.getDia(),
                e.getObserv(),
                e.getDiaAnt(),
                e.getMesAnt(),
                e.getAnoAnt(),
                e.getVutAnt(),
                e.getCostoAnt(),
                e.getBandUfv(),
                e.getCodRube(),
                e.getNroConv(),
                e.getFeult(),
                e.getUsuar(),
                e.getApiEstado(),
                e.getCodigoSec(),
                e.getBanderas(),
                e.getFecMod(),
                e.getUsuMod(),
                e.getUnidad() == null ? null : e.getUnidad().getId(),
                e.getGrupo() == null ? null : e.getGrupo().getId(),
                e.getAuxiliar() == null ? null : e.getAuxiliar().getId(),
                e.getOficina() == null ? null : e.getOficina().getId(),
                e.getResponsable() == null ? null : e.getResponsable().getId(),
                e.getEstado() == null ? null : e.getEstado().getId(),
                e.getOrganismoFin() == null ? null : e.getOrganismoFin().getId()
        );
    }

    @Transactional(readOnly = true)
    public UnidadAdmin unidad() {
        var u = contexto.unidadExistenteOpcional();
        if (u == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "Falta la unidad administrativa configurada");
        return u;
    }

    public List<ActivoFijo> ordenados() {
        return repository.findByUnidadIdOrderByCodigoAscIdAsc(unidad().getId());
    }

    private static ResponseStatusException invalido(String mensaje) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
    }

    private static String texto(String valor, int max, String id, String etiqueta) {
        String limpio = valor == null ? "" : valor.strip();
        if (limpio.length() > max) throw campo(id, etiqueta + " admite hasta " + max + " caracteres");
        return limpio.isEmpty() ? null : limpio;
    }

    private static <T> T referencia(JpaRepository<T, Long> repo, Long id, String nombre) {
        if (id == null) throw campo(nombre, "Seleccione " + nombre);
        return repo.findById(id).orElseThrow(() -> campo(nombre, "No existe " + nombre));
    }

    private String codigoAlta(String valor) {
        if (valor == null || valor.isBlank()) throw campo("codigo", "El codigo no puede quedar vacio");
        String codigo = valor.strip().toUpperCase(java.util.Locale.ROOT);
        if (codigo.length() > 15) throw campo("codigo", "El código admite hasta 15 caracteres");
        return codigo;
    }

    @Transactional(readOnly = true)
    public String impedimentoCodigo(String entrada) {
        return impedimentoCodigo(unidad().getId(), codigoAlta(entrada), null);
    }

    private String impedimentoCodigo(Long unidad, String codigo, Long actual) {
        if (actual == null && repository.codigoEnBajas(unidad, codigo))
            return "No se puede utilizar el codigo de un activo dado de baja.";
        return repository.codigoUsado(unidad, codigo, actual)
                ? "El codigo introducido ya existe, ingrese uno que no exista" : null;
    }

    public static class CampoInvalido extends ResponseStatusException {
        public final String campo;
        CampoInvalido(HttpStatus status, String campo, String mensaje) {
            super(status, mensaje);
            this.campo = campo;
        }
    }

    private static CampoInvalido campo(String nombre, String mensaje) {
        return new CampoInvalido(HttpStatus.BAD_REQUEST, nombre, mensaje);
    }

    private void apply(AltaActivoRequest d, ActivoFijo a) {
        String codigo = a.getId() == null ? codigoAlta(d.codigo()) : a.getCodigo();
        String impedimento = impedimentoCodigo(a.getUnidad().getId(), codigo.toUpperCase(java.util.Locale.ROOT), a.getId());
        if (impedimento != null) throw new CampoInvalido(HttpStatus.CONFLICT, "codigo", impedimento);
        if (d.dia() == null || d.mes() == null || d.ano() == null || d.ano() < 1000 || d.ano() > 9999)
            throw campo("fecha", "Fecha de incorporación inválida");
        try { LocalDate.of(d.ano(), d.mes(), d.dia()); }
        catch (DateTimeException e) { throw campo("fecha", "Fecha de incorporación inválida"); }
        if (d.descrip() == null || d.descrip().isBlank())
            throw campo("descripcion", "El activo debe tener necesariamente una descripcion.");
        if (d.descrip().strip().length() > 150) throw campo("descripcion", "La descripción admite hasta 150 caracteres");
        if (d.estadoId() == null) throw campo("estado", "Falta  el estado del activo.");
        var estado = estadoRepository.findById(d.estadoId()).orElseThrow(() -> campo("estado", "No existe el estado físico"));
        if (d.grupoId() == null) throw campo("grupo", "El grupo no debe estar vacio.");
        var grupo = grupoRepository.findById(d.grupoId()).orElseThrow(() -> campo("grupo", "No existe el grupo"));
        if (d.auxiliarId() == null) throw campo("auxiliar", "Debe existir un Auxiliar.");
        var aux = auxiliarRepository.findById(d.auxiliarId()).orElseThrow(() -> campo("auxiliar", "No existe el auxiliar"));
        if (!aux.getGrupo().getId().equals(grupo.getId()) || !aux.getUnidad().getId().equals(a.getUnidad().getId()))
            throw campo("auxiliar", "El auxiliar no pertenece al grupo y unidad seleccionados");
        if (d.codOfic() == null && d.oficinaId() == null) throw campo("oficina", "Debe existir una oficina.");
        var oficina = d.codOfic() == null ? referencia(oficinaRepository, d.oficinaId(), "oficina")
                : oficinas.getPorCodigo(d.codOfic());
        if (d.oficinaId() != null && !d.oficinaId().equals(oficina.getId())) throw campo("oficina", "La oficina es incoherente");
        var responsable = responsableAsignable(oficina, d.responsableId());
        if (d.costo() == null || d.costo().signum() <= 0) throw campo("costo", "Indicar el costo del activo.");
        if (d.costo().scale() > 2 || d.costo().compareTo(new BigDecimal("999999999999.99")) > 0)
            throw campo("costo", "Costo inicial fuera de N(15,2)");
        a.setGrupo(grupo);
        a.setVidaUtil(grupo.getVidaUtil() == null ? null : BigDecimal.valueOf(grupo.getVidaUtil()));
        a.setAuxiliar(aux);
        a.setOficina(oficina);
        a.setResponsable(responsable);
        a.setEstado(estado);
        a.setOrganismoFin(d.organismoFinId() == null ? null : referencia(organismoFinRepository, d.organismoFinId(), "organismo"));
        a.setCodigo(codigo);
        a.setCodigoSec(texto(d.codigoSec(), 15, "adi", "Código adicional"));
        a.setDescrip(texto(d.descrip(), 150, "descripcion", "Descripción"));
        a.setCodRube(texto(d.codRube(), 15, "rube", "ID Bien"));
        a.setNroConv(texto(d.nroConv(), 10, "convenio", "Convenio"));
        a.setCosto(d.costo());
        a.setDia(d.dia());
        a.setMes(d.mes());
        a.setAno(d.ano());
        a.setObserv(d.observ());
        a.setFeult(LocalDate.now());
        a.setUsuar(contexto.usuarioPrueba());
    }

    private Responsable responsableAsignable(Oficina oficina, Long idResponsable) {
        contexto.exigirEnContexto(oficina);
        if (idResponsable == null) throw campo("responsable", "Debe existir un Responsable.");
        var responsable = responsableRepository.bloquear(idResponsable)
                .orElseThrow(() -> campo("responsable", "No existe el responsable"));
        if (!responsable.getOficina().getId().equals(oficina.getId())) throw campo("responsable", "El responsable pertenece a otra oficina");
        if (!Integer.valueOf(1).equals(oficina.getApiEstado()) || !Integer.valueOf(1).equals(responsable.getApiEstado()))
            throw campo(!Integer.valueOf(1).equals(oficina.getApiEstado()) ? "oficina" : "responsable", "Seleccione una oficina y un responsable activos");
        return responsable;
    }

    @Transactional
    public ActivoFijoDto transferir(Long id, TransferirRequest req) {
        ActivoFijo a = getOrThrow(id);
        Transferencia t = new Transferencia();
        t.setUnidad(a.getUnidad());
        t.setUnidadInicial(a.getUnidad());
        t.setActivo(a);
        t.setCodigo(a.getCodigo());
        var oficina = referencia(oficinaRepository, req.oficinaId(), "oficina");
        t.setOficina(oficina);
        t.setResponsable(responsableAsignable(oficina, req.responsableId()));
        t.setFeult(LocalDate.now());
        t.setUsuar(contexto.usuarioPrueba());
        transferenciaRepository.save(t);
        a.setOficina(t.getOficina());
        a.setResponsable(t.getResponsable());
        return toDto(repository.save(a));
    }

    /** La tabla local conserva 0/1. La vista ACTUAL exporta los valores FoxPro 1/3. */
    @Transactional
    public ActivoFijoDto aprobar(Long id) {
        var a = repository.bloquear(id, unidad().getId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Activo no encontrado en la unidad"));
        if (!Integer.valueOf(0).equals(a.getApiEstado()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se aprueba un activo ELABORADO");
        var hoy = CalculoActivoService.fechaOperacion();
        var motivo = calculos.impedimento(a, hoy);
        if (motivo != null) throw new ResponseStatusException(HttpStatus.CONFLICT, motivo);
        if (a.getCodigo() == null || a.getCodigo().isBlank() || a.getDescrip() == null || a.getDescrip().isBlank() ||
                a.getAuxiliar() == null || !a.getGrupo().getId().equals(a.getAuxiliar().getGrupo().getId()) ||
                !a.getUnidad().getId().equals(a.getAuxiliar().getUnidad().getId()) || a.getEstado() == null || a.getOficina() == null || a.getResponsable() == null || !contexto.pertenece(a.getOficina()) ||
                !a.getOficina().getId().equals(a.getResponsable().getOficina().getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El bien tiene datos de adquisición o referencias incompletos");
        // Ordena la aprobación con el clic Inactivar sobre el mismo responsable.
        responsableRepository.bloquear(a.getResponsable().getId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.CONFLICT, "El responsable ya no existe"));
        a.setApiEstado(1);
        a.setFecMod(hoy);
        a.setUsuMod(contexto.usuarioPrueba());
        return toDto(repository.saveAndFlush(a));
    }
}

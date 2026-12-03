package com.sis414.sis_414_parcial.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "organismo_fin")
public class OrganismoFin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Integer gestion;

    @Column(length = 3)
    private String codigo;

    @Column(length = 100)
    private String descripcion;

    @Column(length = 15)
    private String sigla;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getGestion() { return gestion; }
    public void setGestion(Integer gestion) { this.gestion = gestion; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getSigla() { return sigla; }
    public void setSigla(String sigla) { this.sigla = sigla; }

    @jakarta.persistence.PrePersist
    @jakarta.persistence.PreUpdate
    private void validarFormatoDbf() {
        FormatoDbf.numero("ORGANISMO_FIN.GESTION", gestion, 4, 0);
        FormatoDbf.texto("ORGANISMO_FIN.OF", codigo, 3, false);
        FormatoDbf.texto("ORGANISMO_FIN.DES", descripcion, 100, false);
        FormatoDbf.texto("ORGANISMO_FIN.SIGLA", sigla, 15, false);
    }
}

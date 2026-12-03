package com.sis414.sis_414_parcial.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "estado")
public class Estado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Integer codEstado;

    @Column(length = 10)
    private String nomEstado;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getCodEstado() { return codEstado; }
    public void setCodEstado(Integer codEstado) { this.codEstado = codEstado; }

    public String getNomEstado() { return nomEstado; }
    public void setNomEstado(String nomEstado) { this.nomEstado = nomEstado; }

    @jakarta.persistence.PrePersist
    @jakarta.persistence.PreUpdate
    private void validarFormatoDbf() {
        FormatoDbf.numero("ESTADO.CODESTADO", codEstado, 2, 0);
        FormatoDbf.texto("ESTADO.NOMESTADO", nomEstado, 10, false);
    }
}

package com.soportespagos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "boletas",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_boletas_numero_valor",
                columnNames = {"numero_boleta", "valor_boleta"}
        )
)
public class Boleta {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "boletas_id_seq_generator")
    @SequenceGenerator(name = "boletas_id_seq_generator", sequenceName = "boletas_id_seq", allocationSize = 1)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_persona", nullable = false)
    private Persona persona;

    @NotBlank
    @Size(max = 50)
    @Column(name = "numero_boleta", nullable = false, length = 50)
    private String numeroBoleta;

    @NotNull
    @Positive
    @Column(name = "valor_boleta", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorBoleta;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoBoleta estado;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @NotNull
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "boleta", fetch = FetchType.LAZY)
    private List<Soporte> soportes = new ArrayList<>();

    public Boleta() {
    }

    public Long getId() {
        return id;
    }

    public Persona getPersona() {
        return persona;
    }

    public void setPersona(Persona persona) {
        this.persona = persona;
    }

    public String getNumeroBoleta() {
        return numeroBoleta;
    }

    public void setNumeroBoleta(String numeroBoleta) {
        this.numeroBoleta = numeroBoleta;
    }

    public BigDecimal getValorBoleta() {
        return valorBoleta;
    }

    public void setValorBoleta(BigDecimal valorBoleta) {
        this.valorBoleta = valorBoleta;
    }

    public EstadoBoleta getEstado() {
        return estado;
    }

    public void setEstado(EstadoBoleta estado) {
        this.estado = estado;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<Soporte> getSoportes() {
        return soportes;
    }
}

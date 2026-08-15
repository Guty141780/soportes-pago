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
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "soportes")
public class Soporte {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "soportes_id_seq_generator")
    @SequenceGenerator(name = "soportes_id_seq_generator", sequenceName = "soportes_id_seq", allocationSize = 1)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_persona", nullable = false)
    private Persona persona;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_boleta")
    private Boleta boleta;

    @NotBlank
    @Size(max = 255)
    @Column(name = "nombre_archivo", nullable = false, length = 255)
    private String nombreArchivo;

    @NotBlank
    @Size(max = 255)
    @Column(name = "nombre_original", nullable = false, length = 255)
    private String nombreOriginal;

    @NotBlank
    @Size(max = 500)
    @Column(name = "ruta_storage", nullable = false, length = 500)
    private String rutaStorage;

    @NotBlank
    @Size(max = 100)
    @Column(name = "tipo_archivo", nullable = false, length = 100)
    private String tipoArchivo;

    @NotNull
    @Positive
    @Column(name = "tamano_bytes", nullable = false)
    private Long tamanoBytes;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoSoporte estado;

    @Size(max = 500)
    @Column(name = "motivo_rechazo", length = 500)
    private String motivoRechazo;

    @NotNull
    @Column(name = "fecha_subida", nullable = false)
    private LocalDateTime fechaSubida;

    @NotNull
    @Positive
    @Column(name = "valor_abonado", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorAbonado;

    @Column(name = "fecha_revision")
    private LocalDateTime fechaRevision;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_administrador_revision")
    private Administrador administradorRevision;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @NotNull
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "soporte", fetch = FetchType.LAZY)
    private List<Auditoria> auditorias = new ArrayList<>();

    public Soporte() {
    }

    @AssertTrue(message = "motivo_rechazo es obligatorio cuando el soporte esta rechazado")
    public boolean isMotivoRechazoValido() {
        return estado != EstadoSoporte.RECHAZADO || StringUtils.hasText(motivoRechazo);
    }

    @AssertTrue(message = "los datos de revision no coinciden con el estado del soporte")
    public boolean isRevisionValida() {
        if (estado == EstadoSoporte.PENDIENTE) {
            return fechaRevision == null && administradorRevision == null;
        }
        if (estado == EstadoSoporte.APROBADO || estado == EstadoSoporte.RECHAZADO) {
            return fechaRevision != null && administradorRevision != null;
        }
        return true;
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

    public Boleta getBoleta() {
        return boleta;
    }

    public void setBoleta(Boleta boleta) {
        this.boleta = boleta;
    }

    public String getNombreArchivo() {
        return nombreArchivo;
    }

    public void setNombreArchivo(String nombreArchivo) {
        this.nombreArchivo = nombreArchivo;
    }

    public String getNombreOriginal() {
        return nombreOriginal;
    }

    public void setNombreOriginal(String nombreOriginal) {
        this.nombreOriginal = nombreOriginal;
    }

    public String getRutaStorage() {
        return rutaStorage;
    }

    public void setRutaStorage(String rutaStorage) {
        this.rutaStorage = rutaStorage;
    }

    public String getTipoArchivo() {
        return tipoArchivo;
    }

    public void setTipoArchivo(String tipoArchivo) {
        this.tipoArchivo = tipoArchivo;
    }

    public Long getTamanoBytes() {
        return tamanoBytes;
    }

    public void setTamanoBytes(Long tamanoBytes) {
        this.tamanoBytes = tamanoBytes;
    }

    public EstadoSoporte getEstado() {
        return estado;
    }

    public void setEstado(EstadoSoporte estado) {
        this.estado = estado;
    }

    public String getMotivoRechazo() {
        return motivoRechazo;
    }

    public void setMotivoRechazo(String motivoRechazo) {
        this.motivoRechazo = motivoRechazo;
    }

    public LocalDateTime getFechaSubida() {
        return fechaSubida;
    }

    public void setFechaSubida(LocalDateTime fechaSubida) {
        this.fechaSubida = fechaSubida;
    }

    public BigDecimal getValorAbonado() {
        return valorAbonado;
    }

    public void setValorAbonado(BigDecimal valorAbonado) {
        this.valorAbonado = valorAbonado;
    }

    public LocalDateTime getFechaRevision() {
        return fechaRevision;
    }

    public void setFechaRevision(LocalDateTime fechaRevision) {
        this.fechaRevision = fechaRevision;
    }

    public Administrador getAdministradorRevision() {
        return administradorRevision;
    }

    public void setAdministradorRevision(Administrador administradorRevision) {
        this.administradorRevision = administradorRevision;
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

    public List<Auditoria> getAuditorias() {
        return auditorias;
    }
}

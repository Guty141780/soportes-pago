package com.soportespagos.repository;

import com.soportespagos.entity.Persona;
import com.soportespagos.entity.EstadoSoporte;
import com.soportespagos.entity.Boleta;
import com.soportespagos.entity.Soporte;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SoporteRepository extends JpaRepository<Soporte, Long> {

    List<Soporte> findAllByOrderByFechaSubidaDesc();

    List<Soporte> findByEstadoOrderByFechaSubidaDesc(EstadoSoporte estado);

    List<Soporte> findByPersonaOrderByFechaSubidaDesc(Persona persona);

    List<Soporte> findByBoletaOrderByFechaSubidaDesc(Boleta boleta);

    List<Soporte> findByBoletaIsNullOrderByFechaSubidaDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Soporte s where s.id = :id")
    Optional<Soporte> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select coalesce(sum(s.valorAbonado), 0)
            from Soporte s
            where s.persona = :persona
              and s.estado = :estado
            """)
    BigDecimal sumValorAbonadoByPersonaAndEstado(
            @Param("persona") Persona persona,
            @Param("estado") EstadoSoporte estado
    );

    @Query("""
            select coalesce(sum(s.valorAbonado), 0)
            from Soporte s
            where s.boleta.id = :idBoleta
              and s.estado = :estado
            """)
    BigDecimal sumValorAbonadoByBoletaIdAndEstado(
            @Param("idBoleta") Long idBoleta,
            @Param("estado") EstadoSoporte estado
    );
}

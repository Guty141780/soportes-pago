package com.soportespagos.repository;

import com.soportespagos.entity.Boleta;
import com.soportespagos.entity.Persona;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BoletaRepository extends JpaRepository<Boleta, Long> {

    List<Boleta> findByPersonaOrderByNumeroBoletaAsc(Persona persona);

    Optional<Boleta> findByIdAndPersona(Long id, Persona persona);

    Optional<Boleta> findByNumeroBoletaAndPersona(String numeroBoleta, Persona persona);

    Optional<Boleta> findByNumeroBoleta(String numeroBoleta);

    boolean existsByNumeroBoletaAndValorBoleta(String numeroBoleta, BigDecimal valorBoleta);

    @Query("""
            select distinct b
            from Boleta b
            join fetch b.persona
            left join fetch b.soportes
            """)
    List<Boleta> findAllWithPersonaAndSoportes();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Boleta b where b.id = :id")
    Optional<Boleta> findByIdForUpdate(@Param("id") Long id);
}

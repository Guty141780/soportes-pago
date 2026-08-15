package com.soportespagos.repository;

import com.soportespagos.entity.Persona;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PersonaRepository extends JpaRepository<Persona, Long> {

    Optional<Persona> findByNumeroCelular(String numeroCelular);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Persona p where p.numeroCelular = :numeroCelular")
    Optional<Persona> findByNumeroCelularForUpdate(@Param("numeroCelular") String numeroCelular);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Persona p where p.id = :id")
    Optional<Persona> findByIdForUpdate(@Param("id") Long id);
}

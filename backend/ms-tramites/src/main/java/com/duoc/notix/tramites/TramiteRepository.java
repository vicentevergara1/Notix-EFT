package com.duoc.notix.tramites;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface TramiteRepository extends JpaRepository<TramiteEntity, Long> {
    List<TramiteEntity> findByUsuarioIdOrderByIdDesc(Long usuarioId);

    List<TramiteEntity> findAllByOrderByIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TramiteEntity t where t.id = :id")
    Optional<TramiteEntity> buscarParaModificar(Long id);
}

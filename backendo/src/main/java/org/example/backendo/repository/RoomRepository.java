package org.example.backendo.repository;

import jakarta.persistence.LockModeType;
import org.example.backendo.model.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository       //grazie a questa annotazione specifichiamo che la classe si occupa di archiviare, recuperare o cercare dei dati

public interface RoomRepository extends JpaRepository<Room, Long> {
    Optional<Room> findByNomeStanza(String nomeStanza);

    List<Room> findByDisponibileTrue();

    /**
     * Lock pessimistico (SELECT ... FOR UPDATE) sulla stanza durante la creazione di una prenotazione,
     * per serializzare le richieste concorrenti ed evitare overbooking.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r where r.id = :id")
    Optional<Room> findByIdWithLock(@Param("id") Long id);

}

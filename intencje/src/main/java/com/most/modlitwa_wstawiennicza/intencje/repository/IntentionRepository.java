package com.most.modlitwa_wstawiennicza.intencje.repository;


import com.most.modlitwa_wstawiennicza.intencje.model.Intention;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;


public interface IntentionRepository extends JpaRepository<Intention, UUID> {
Optional<Intention> findBySourceEmailId(String sourceEmailId);
// find all with status NEW or ASSIGNED
@Query("SELECT i FROM Intention i WHERE NOT EXISTS (" +
       "  SELECT a FROM Assignment a WHERE a.intention = i AND a.batch.sent = true" +
       ")")
List<Intention> findAllNotInSentBatches();

List<Intention> findAllByReceivedAtBetween(OffsetDateTime start, OffsetDateTime end);

//return only field hash for all intentions as a hashset
@Query("SELECT i.hash FROM Intention i")
Set<String> findAllHashes();
}
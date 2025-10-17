package com.most.modlitwa_wstawiennicza.intencje.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.most.modlitwa_wstawiennicza.intencje.model.Participant;
import java.util.List;
import java.util.UUID;


public interface ParticipantRepository extends JpaRepository<Participant, UUID> {
List<Participant> findAllByActive(boolean active);
}
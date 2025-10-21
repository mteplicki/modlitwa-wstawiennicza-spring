package com.most.modlitwa_wstawiennicza.intencje.service;

import java.util.List;
import java.util.UUID;

import com.most.modlitwa_wstawiennicza.intencje.model.Participant;
import com.most.modlitwa_wstawiennicza.intencje.repository.ParticipantRepository;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;

@Service
public class ParticipantService {
    private final ParticipantRepository participantRepository;
    public ParticipantService(ParticipantRepository participantRepository) {
        this.participantRepository = participantRepository;
    }

    public List<Participant> getActiveParticipants() {
        return participantRepository.findAllByActive(true);
    }

    public List<Participant> getAllParticipants() {
        return participantRepository.findAll();
    }

    public Participant createNewParticipant(String name, String email) {
        Participant participant = new Participant();
        participant.setId(null); // Ensure ID is null for new entity
        participant.setActive(true); // New participants are active by default
        participant.setName(name);
        participant.setEmail(email);
        return participantRepository.save(participant);
    }

    @Transactional
    public Participant updateParticipant(UUID id, String name, String email, boolean active) {
        Participant participant = participantRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nie znaleziono uczestnika o ID: " + id));
        participant.setName(name);
        participant.setEmail(email);
        participant.setActive(active);
        return participantRepository.save(participant);
    }

    @Transactional
    public void deleteParticipant(UUID id) {
        if (!participantRepository.existsById(id)) {
            throw new IllegalArgumentException("Nie znaleziono uczestnika o ID: " + id);
        }
        participantRepository.deleteById(id);
    }

    public Participant getParticipantById(UUID id) {
        return participantRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nie znaleziono uczestnika o ID: " + id));
    }

    @Transactional
    public void deactivateParticipant(UUID id) {
        Participant participant = participantRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nie znaleziono uczestnika o ID: " + id));
        participant.setActive(false);
        participantRepository.save(participant);
    }

    
}

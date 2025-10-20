package com.most.modlitwa_wstawiennicza.intencje.service;

import com.most.modlitwa_wstawiennicza.intencje.repository.*;
import com.most.modlitwa_wstawiennicza.intencje.model.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import java.time.OffsetDateTime;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;


@Service
public class AssignmentService {
    private final AssignmentBatchRepository batchRepository;
    private final IntentionRepository intentionRepository;
    private final ParticipantRepository participantRepository;
    private final AssignmentRepository assignmentRepository;
    private final JavaMailSender mailSender;
    private final MailSenderService mailSenderService;

    public AssignmentService(AssignmentBatchRepository batchRepository,
                             IntentionRepository intentionRepository,
                             ParticipantRepository participantRepository,
                             AssignmentRepository assignmentRepository,
                             JavaMailSender mailSender,
                             MailSenderService mailSenderService) {
        this.batchRepository = batchRepository;
        this.intentionRepository = intentionRepository;
        this.participantRepository = participantRepository;
        this.assignmentRepository = assignmentRepository;
        this.mailSender = mailSender;
        this.mailSenderService = mailSenderService;
    }


    @Transactional
    public AssignmentBatch createNewBatch() {
        List<Intention> unassignedIntentions = intentionRepository.findAllNotInSentBatches();
        List<Participant> participants = participantRepository.findAllByActive(true);

        if (unassignedIntentions.isEmpty() || participants.isEmpty()) {
            throw new IllegalStateException("Brak intencji lub uczestników do przydzielenia.");
        }

        AssignmentBatch batch = new AssignmentBatch();

        int participantCount = participants.size();
        int intentionCount = unassignedIntentions.size();

        if (intentionCount >= participantCount) {
            // klasyczne: każdemu uczestnikowi przydzielamy co najmniej jedną intencję systemem round-robin
            Iterator<Intention> it = unassignedIntentions.iterator();

            // pozostałe intencje — rozdzielaj round-robin
            int idx = 0;
            while (it.hasNext()) {
                Intention intention = it.next();
                Participant participant = participants.get(idx % participantCount);
                Assignment assignment = new Assignment();
                assignment.setIntention(intention);
                assignment.setParticipant(participant);
                assignment.setBatch(batch);
                batch.getAssignments().add(assignment);
                idx++;
            }
        } else {
            // mniej intencji niż uczestników:
            // 1) każda intencja przypisana przynajmniej raz (do pierwszych intentionCount uczestników)
            for (int i = 0; i < intentionCount; i++) {
                Intention intention = unassignedIntentions.get(i);
                Participant participant = participants.get(i);
                Assignment assignment = new Assignment();
                assignment.setIntention(intention);
                assignment.setParticipant(participant);
                assignment.setBatch(batch);
                batch.getAssignments().add(assignment);
            }

            // 2) pozostałym uczestnikom przypiszemy intencje ponownie (round-robin po istniejących intencjach)
            for (int i = intentionCount; i < participantCount; i++) {
                Intention intention = unassignedIntentions.get(i % intentionCount);
                Participant participant = participants.get(i);
                Assignment assignment = new Assignment();
                assignment.setIntention(intention);
                assignment.setParticipant(participant);
                assignment.setBatch(batch);
                batch.getAssignments().add(assignment);
            }
        }

        batchRepository.save(batch);

        return batch;
    }

    //delete Assignment by id
    @Transactional
    public void deleteAssignment(UUID assignmentId) {
        if (!assignmentRepository.existsById(assignmentId)) {
            throw new IllegalArgumentException("Nie znaleziono zadania o ID: " + assignmentId);
        }
        assignmentRepository.deleteById(assignmentId);
    }

    // add Assignment to existing batch
    @Transactional
    public void addAssignmentToBatch(UUID batchId, Assignment assignment) {
        AssignmentBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new IllegalArgumentException("Nie znaleziono batcha o ID: " + batchId));
        assignment.setBatch(batch);
        assignmentRepository.save(assignment);
    }

    @Transactional
    public void markBatchAsSent(UUID batchId) {
        AssignmentBatch batch = batchRepository.findById(batchId)
        .orElseThrow(() -> new IllegalArgumentException("Nie znaleziono batcha o ID: " + batchId));
        batch.setSent(true);
        batchRepository.save(batch);
    }

    @Transactional
    public void sendAssignments(UUID batchId, String emailContent) {
        AssignmentBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new IllegalArgumentException("Nie znaleziono batcha o ID: " + batchId));
        if (batch.isSent()) {
            throw new IllegalStateException("Batch o ID: " + batchId + " został już wysłany.");
        }

        List<Assignment> assignments = batch.getAssignments();
        if (assignments == null || assignments.isEmpty()) {
            throw new IllegalStateException("Batch nie zawiera przypisań do wysłania.");
        }

        List<String> failures = new ArrayList<>();

        // uruchom wysyłkę asynchronicznie dla każdego assignment
        List<CompletableFuture<Boolean>> futures = assignments.stream()
                .map(assignment -> mailSenderService.sendAssignmentEmail(assignment, emailContent))
                .collect(Collectors.toList());

        // czekaj na wszystkie wyniki
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        // sprawdź rezultaty
        for (int i = 0; i < assignments.size(); i++) {
            boolean ok = futures.get(i).join();
            Assignment assignment = assignments.get(i);
            if (!ok) {
                Participant participant = assignment.getParticipant();
                String email = participant != null ? participant.getEmail() : "brak";
                failures.add("Błąd wysyłki do " + email + " (assignment id=" + assignment.getId() + ")");
            } else {
                assignment.setAssignedBy("auto");
                assignmentRepository.save(assignment);
            }
        }

        if (!failures.isEmpty()) {
            failures.forEach(System.err::println);
            throw new RuntimeException("Nie udało się wysłać wszystkich wiadomości. Szczegóły w logu.");
        }

        batch.setSent(true);
        batchRepository.save(batch);
    }

    @Transactional
    public void deleteBatch(UUID batchId) {
        if (!batchRepository.existsById(batchId)) {
            throw new IllegalArgumentException("Nie znaleziono batcha o ID: " + batchId);
        }
        batchRepository.deleteById(batchId);
    }

    //create list of all dates of sent batches
    public List<OffsetDateTime> getAllDatesOfSentBatches() {
        return batchRepository.findAllDatesBySentTrueOrderByCreatedAtDesc();
    }

    public Optional<AssignmentBatch> getBatchByCreatedAt(OffsetDateTime createdAt) {
        return batchRepository.findByCreatedAt(createdAt);
    }

    
}
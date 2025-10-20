package com.most.modlitwa_wstawiennicza.intencje.controller;

import com.most.modlitwa_wstawiennicza.intencje.model.AssignmentBatch;
import com.most.modlitwa_wstawiennicza.intencje.model.Intention;
import com.most.modlitwa_wstawiennicza.intencje.model.Participant;
import com.most.modlitwa_wstawiennicza.intencje.repository.AssignmentBatchRepository;
import com.most.modlitwa_wstawiennicza.intencje.repository.IntentionRepository;
import com.most.modlitwa_wstawiennicza.intencje.repository.ParticipantRepository;
import com.most.modlitwa_wstawiennicza.intencje.service.AssignmentService;
import com.most.modlitwa_wstawiennicza.intencje.service.IntentionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
public class AdminRestController {

    private final IntentionRepository intentionRepository;
    private final ParticipantRepository participantRepository;
    private final AssignmentService assignmentService;
    private final IntentionService intentionService;
    private final AssignmentBatchRepository batchRepository;

    public AdminRestController(IntentionRepository intentionRepository,
                               ParticipantRepository participantRepository,
                               AssignmentService assignmentService,
                               IntentionService intentionService,
                               AssignmentBatchRepository batchRepository) {
        this.intentionRepository = intentionRepository;
        this.participantRepository = participantRepository;
        this.assignmentService = assignmentService;
        this.intentionService = intentionService;
        this.batchRepository = batchRepository;
    }

    // pobierz intencje, które nie są w wysłanych batchach
    @GetMapping("/intentions/unassigned")
    public ResponseEntity<List<Intention>> getUnassignedIntentions() {
        List<Intention> list = intentionRepository.findAllNotInSentBatches();
        return ResponseEntity.ok(list);
    }

    // import z Gmaila (uruchamia import i zwraca liczbę zaimportowanych)
    @PostMapping("/intentions/import")
    public ResponseEntity<Integer> importFromGmail() {
        int imported = intentionService.importIntentionsFromGmail();
        return ResponseEntity.ok(imported);
    }

    // import wszystkich intencji w danym zakresie dat
    @GetMapping("/intentions")
    public ResponseEntity<List<Intention>> getIntentionsBetweenDates(
            @RequestParam("start") String start,
            @RequestParam("end") String end) {
        List<Intention> list = intentionService.getAllIntentionsBetweenDates(
                IntentionService.parseDateTime(start),
                IntentionService.parseDateTime(end));
        return ResponseEntity.ok(list);
    }

    // utwórz nowy batch (przydzielenie)
    @PostMapping("/batches")
    public ResponseEntity<AssignmentBatch> createBatch() {
        AssignmentBatch batch = assignmentService.createNewBatch();
        return ResponseEntity.status(HttpStatus.CREATED).body(batch);
    }

    // wyślij batch (e-maile)
    @PostMapping("/batches/{id}/send")
    public ResponseEntity<?> sendBatch(@PathVariable("id") UUID id, @RequestBody(required = false) String emailContent) {
        try {
            assignmentService.sendAssignments(id, emailContent);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(e.getMessage());
        }
    }

    // pomocnicze: lista uczestników
    @GetMapping("/participants")
    public ResponseEntity<List<Participant>> listParticipants() {
        return ResponseEntity.ok(participantRepository.findAll());
    }

    // pomocnicze: pobierz batch po id
    @GetMapping("/batches/{id}")
    public ResponseEntity<AssignmentBatch> getBatch(@PathVariable("id") UUID id) {
        return batchRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    // pomocnicze: pobierz batch po dacie utworzenia
    @GetMapping("/batches/by-date")
    public ResponseEntity<AssignmentBatch> getBatchByDate(@RequestParam("createdAt") String createdAt) {
        OffsetDateTime dateTime = IntentionService.parseDateTime(createdAt);
        return batchRepository.findByCreatedAt(dateTime)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    // pomocnicze: lista dat wysłanych batchy
    @GetMapping("/batches/sent-dates")
    public ResponseEntity<List<OffsetDateTime>> getSentBatchDates() {
        List<OffsetDateTime> dates = assignmentService.getAllDatesOfSentBatches();
        return ResponseEntity.ok(dates);
    }

}
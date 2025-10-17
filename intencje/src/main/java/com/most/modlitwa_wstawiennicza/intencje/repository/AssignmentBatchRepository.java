package com.most.modlitwa_wstawiennicza.intencje.repository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.Query;

import com.most.modlitwa_wstawiennicza.intencje.model.AssignmentBatch;

public interface AssignmentBatchRepository extends org.springframework.data.jpa.repository.JpaRepository<AssignmentBatch, UUID> {
    //return only dates of sent batches
    @Query("SELECT ab.createdAt FROM AssignmentBatch ab WHERE ab.sent = true ORDER BY ab.createdAt DESC")
    java.util.List<OffsetDateTime> findAllDatesBySentTrueOrderByCreatedAtDesc();

    //return batch with selected date
    Optional<AssignmentBatch> findByCreatedAt(OffsetDateTime createdAt);
}


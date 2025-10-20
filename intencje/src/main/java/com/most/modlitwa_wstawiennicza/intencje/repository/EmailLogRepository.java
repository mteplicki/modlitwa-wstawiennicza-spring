package com.most.modlitwa_wstawiennicza.intencje.repository;

import com.most.modlitwa_wstawiennicza.intencje.model.EmailLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EmailLogRepository extends JpaRepository<EmailLog, UUID> {
}
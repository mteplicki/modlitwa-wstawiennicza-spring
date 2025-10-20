package com.most.modlitwa_wstawiennicza.intencje.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "email_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailLog {
    @Id
    @GeneratedValue
    private UUID id;

    private String toAddress;
    private String subject;

    @Column(columnDefinition = "text")
    private String body;

    private OffsetDateTime sentAt;
    private boolean success;

    @Column(columnDefinition = "text")
    private String errorMessage;

    private Integer attempts;

    private UUID assignmentId;
}
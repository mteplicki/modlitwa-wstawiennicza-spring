package com.most.modlitwa_wstawiennicza.intencje.model;

import jakarta.persistence.*;
import lombok.*;
import java.util.UUID;

@Entity
@Table(name = "assignments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Assignment {
    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    private AssignmentBatch batch;


    @ManyToOne
    private Intention intention;

    @ManyToOne
    private Participant participant;

    private String assignedBy; // 'auto' or admin username
}
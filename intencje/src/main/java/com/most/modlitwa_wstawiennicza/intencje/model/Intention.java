package com.most.modlitwa_wstawiennicza.intencje.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;


@Entity
@Table(name = "intentions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Intention {
    @Id
    @GeneratedValue
    private UUID id;

    private String subject;

    @Column(columnDefinition = "TEXT")
    private String content;

    private String senderName;

    private OffsetDateTime receivedAt;

    @OneToMany(mappedBy = "intention", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Assignment> assignments = List.of();

    @Column(unique = true)
    private String hash;
}
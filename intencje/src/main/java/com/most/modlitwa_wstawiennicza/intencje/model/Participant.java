package com.most.modlitwa_wstawiennicza.intencje.model;

import jakarta.persistence.*;
import lombok.*;
import java.util.List;
import java.util.ArrayList;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "participants")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Participant {
    @Id
    @GeneratedValue
    private UUID id;
    private String name;
    private String email;
    private OffsetDateTime lastAssignedAt;
    private boolean active;

    @OneToMany(mappedBy = "participant")
    @Builder.Default
    private List<Assignment> assignments = new ArrayList<>();
}

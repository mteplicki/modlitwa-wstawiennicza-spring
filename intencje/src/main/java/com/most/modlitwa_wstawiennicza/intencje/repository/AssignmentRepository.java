package com.most.modlitwa_wstawiennicza.intencje.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.most.modlitwa_wstawiennicza.intencje.model.Assignment;
import java.util.UUID;


public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {
    //find all not 
}

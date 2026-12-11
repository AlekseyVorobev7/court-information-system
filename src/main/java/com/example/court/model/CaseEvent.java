package com.example.court.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity @Table(name="case_events") @Getter @Setter
public class CaseEvent {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false) private CourtCase courtCase;
    @Column(nullable=false) private LocalDateTime occurredAt;
    @Column(nullable=false) private String title;
    @Column(length=4000) private String details;
    @Column(nullable=false) private String actor;
}

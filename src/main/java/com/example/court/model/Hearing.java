package com.example.court.model;
import jakarta.persistence.*; import lombok.Getter; import lombok.Setter;
import java.time.LocalDateTime;
@Entity @Table(name="hearings") @Getter @Setter public class Hearing {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false) private CourtCase courtCase;
 @Column(nullable=false) private LocalDateTime startsAt;
 private LocalDateTime endsAt;
 private String room; private String result;
 @Column(columnDefinition="text") private String transcript;
}

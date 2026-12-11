package com.example.court.model;
import jakarta.persistence.*; import lombok.Getter; import lombok.Setter;
import java.time.LocalDate;
@Entity @Table(name="court_cases") @Getter @Setter public class CourtCase {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,unique=true) private String caseNumber;
 @Column(nullable=false) private String title;
 @Column(nullable=false) private String category;
 @Column(nullable=false) private String status;
 private String judge;
 private LocalDate receivedAt;
 @Column(length=4000) private String description;
}

package com.example.court.model;
import jakarta.persistence.*; import lombok.Getter; import lombok.Setter;
@Entity @Table(name="case_photos") @Getter @Setter public class CasePhoto {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false) private CourtCase courtCase;
 @Column(nullable=false) private String fileName;
 @Column(nullable=false) private String contentType;
 @Column(nullable=false, columnDefinition="bytea") private byte[] content;
 private String description;
}

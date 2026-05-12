package com.election.insights.model.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "parties")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Party {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true, length = 20)
    private String abbreviation;

    @Column(nullable = false, length = 7)
    private String colorHex;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}

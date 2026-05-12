package com.election.insights.model.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "elections",
    uniqueConstraints = @UniqueConstraint(columnNames = {"year", "type"}))
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Election {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int year;

    @Column(nullable = false)
    private String type;
}

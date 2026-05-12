package com.election.insights.model.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "states")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class State {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true, length = 10)
    private String code;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}

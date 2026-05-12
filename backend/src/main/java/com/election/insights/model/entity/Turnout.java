package com.election.insights.model.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "turnout",
    uniqueConstraints = @UniqueConstraint(columnNames = {"constituency_id", "election_id"}))
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Turnout {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "constituency_id", nullable = false)
    private Constituency constituency;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "election_id", nullable = false)
    private Election election;

    @Column(nullable = false)
    private long votesPolled;

    @Column(nullable = false)
    private double turnoutPct;
}

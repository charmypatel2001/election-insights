package com.election.insights.repository;

import com.election.insights.model.entity.Turnout;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TurnoutRepository extends JpaRepository<Turnout, Long> {
    boolean existsByConstituencyIdAndElectionId(Long constituencyId, Long electionId);
}

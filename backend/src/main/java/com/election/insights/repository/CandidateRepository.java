package com.election.insights.repository;

import com.election.insights.model.entity.Candidate;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {
    List<Candidate> findByConstituencyIdAndElectionIdOrderByVoteCountDesc(Long constituencyId, Long electionId);
    List<Candidate> findByElectionId(Long electionId);
    List<Candidate> findByNameContainingIgnoreCaseOrderByName(String name);
    List<Candidate> findByNameIgnoreCaseOrderByElectionIdDesc(String name);
}

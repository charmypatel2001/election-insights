package com.election.insights.repository;

import com.election.insights.model.entity.Party;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PartyRepository extends JpaRepository<Party, Long> {
    Optional<Party> findByAbbreviation(String abbreviation);
    long count();
}

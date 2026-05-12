package com.election.insights.repository;

import com.election.insights.model.entity.Constituency;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ConstituencyRepository extends JpaRepository<Constituency, Long> {
    Optional<Constituency> findByStateIdAndNameAndYear(Long stateId, String name, int year);
}

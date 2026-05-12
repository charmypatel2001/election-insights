package com.election.insights.repository;

import com.election.insights.model.entity.Election;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ElectionRepository extends JpaRepository<Election, Long> {
    Optional<Election> findByYearAndType(int year, String type);
}

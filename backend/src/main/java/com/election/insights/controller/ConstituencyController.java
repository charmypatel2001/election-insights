package com.election.insights.controller;

import com.election.insights.dto.ConstituencyResultDto;
import com.election.insights.service.ElectionQueryService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/constituencies")
@RequiredArgsConstructor
public class ConstituencyController {

    private final ElectionQueryService queryService;

    @GetMapping("/{id}/result")
    public ResponseEntity<ConstituencyResultDto> getResult(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") Long electionId) {
        try {
            return ResponseEntity.ok(queryService.getConstituencyResult(id, electionId));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }
}

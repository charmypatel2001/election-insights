package com.election.insights.controller;

import com.election.insights.dto.*;
import com.election.insights.service.ElectionQueryService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ElectionController {

    private final ElectionQueryService queryService;

    @GetMapping("/elections")
    public List<ElectionDto> listElections() {
        return queryService.listElections();
    }

    @GetMapping("/elections/{id}/summary")
    public ResponseEntity<ElectionSummaryDto> getSummary(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(queryService.getSummary(id));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/elections/{id}/party-tally")
    public ResponseEntity<List<PartyTallyDto>> getPartyTally(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(queryService.getPartyTally(id));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/elections/{id}/close-contests")
    public ResponseEntity<List<CloseContestDto>> getCloseContests(
            @PathVariable Long id,
            @RequestParam(defaultValue = "20") int limit) {
        try {
            return ResponseEntity.ok(queryService.getCloseContests(id, limit));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/elections/{id}/turnout")
    public ResponseEntity<List<TurnoutDto>> getTurnout(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(queryService.getTurnout(id));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/elections/{id}/constituencies")
    public ResponseEntity<Page<ConstituencyListItemDto>> listConstituencies(
            @PathVariable Long id,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String party,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            return ResponseEntity.ok(queryService.listConstituencies(id, state, party, q, page, size));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/elections/{id}/heatmap")
    public ResponseEntity<List<HeatmapItemDto>> getHeatmap(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(queryService.getHeatmap(id));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/politicians")
    public ResponseEntity<org.springframework.data.domain.Page<PoliticianListItemDto>> searchPoliticians(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(queryService.searchPoliticians(q, page, size));
    }

    @GetMapping("/politicians/{name}")
    public ResponseEntity<PoliticianProfileDto> getPoliticianProfile(
            @PathVariable String name) {
        try {
            return ResponseEntity.ok(queryService.getPoliticianProfile(name));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/states")
    public List<StateDto> listStates() {
        return queryService.listStates();
    }

    @GetMapping("/parties")
    public List<PartyDto> listParties() {
        return queryService.listParties();
    }
}

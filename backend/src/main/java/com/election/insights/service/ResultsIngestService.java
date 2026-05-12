package com.election.insights.service;

import com.election.insights.dto.IngestResultDto;
import com.election.insights.model.entity.*;
import com.election.insights.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResultsIngestService {

    private static final List<String> REQUIRED_HEADERS = List.of(
            "state", "constituency", "candidate", "party", "party_abbr",
            "party_color", "votes", "total_electors", "votes_polled");
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    private final PartyRepository        partyRepo;
    private final StateRepository        stateRepo;
    private final ElectionRepository     electionRepo;
    private final ConstituencyRepository constituencyRepo;
    private final CandidateRepository    candidateRepo;
    private final TurnoutRepository      turnoutRepo;
    private final CacheManager           cacheManager;

    @Transactional
    public IngestResultDto ingest(MultipartFile file, Long electionId) throws Exception {
        if (file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("File exceeds 5 MB limit");
        }

        Election election = electionRepo.findById(electionId)
                .orElseThrow(() -> new IllegalArgumentException("Election " + electionId + " not found"));

        List<IngestResultDto.IngestError> errors = new ArrayList<>();
        int partiesCreated       = 0;
        int statesCreated        = 0;
        int constituenciesCreated = 0;
        int candidatesCreated    = 0;

        Map<String, State>        states         = new HashMap<>();
        Map<String, Party>        parties        = new HashMap<>();
        Map<String, Constituency> constituencies = new HashMap<>();

        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .build()
                     .parse(reader)) {

            // Validate headers
            Set<String> headers = parser.getHeaderMap().keySet();
            for (String required : REQUIRED_HEADERS) {
                if (!headers.contains(required)) {
                    throw new IllegalArgumentException("Missing required column: " + required);
                }
            }

            List<CSVRecord> records = parser.getRecords();

            // Pass 1: upsert states + parties
            for (CSVRecord r : records) {
                String stateName  = r.get("state").trim();
                String partyAbbr  = r.get("party_abbr").trim();
                String partyName  = r.get("party").trim();
                String partyColor = r.get("party_color").trim();

                if (!states.containsKey(stateName)) {
                    boolean isNew = stateRepo.findByName(stateName).isEmpty();
                    State state   = stateRepo.findByName(stateName).orElseGet(() -> {
                        String code = stateName.substring(0, Math.min(2, stateName.length())).toUpperCase();
                        return stateRepo.save(State.builder().name(stateName).code(code).build());
                    });
                    if (isNew) statesCreated++;
                    states.put(stateName, state);
                }

                if (!parties.containsKey(partyAbbr)) {
                    boolean isNew = partyRepo.findByAbbreviation(partyAbbr).isEmpty();
                    Party party   = partyRepo.findByAbbreviation(partyAbbr).orElseGet(() ->
                            partyRepo.save(Party.builder()
                                    .name(partyName).abbreviation(partyAbbr).colorHex(partyColor).build()));
                    if (isNew) partiesCreated++;
                    parties.put(partyAbbr, party);
                }
            }

            // Pass 2: upsert constituencies
            for (CSVRecord r : records) {
                String stateName        = r.get("state").trim();
                String constituencyName = r.get("constituency").trim();
                long   totalElectors    = Long.parseLong(r.get("total_electors").trim());
                long   votesPolled      = Long.parseLong(r.get("votes_polled").trim());
                String key              = stateName + "|" + constituencyName;

                if (!constituencies.containsKey(key)) {
                    State state = states.get(stateName);
                    boolean isNew = constituencyRepo
                            .findByStateIdAndNameAndYear(state.getId(), constituencyName, 2024).isEmpty();
                    Constituency con = constituencyRepo
                            .findByStateIdAndNameAndYear(state.getId(), constituencyName, 2024)
                            .orElseGet(() -> constituencyRepo.save(Constituency.builder()
                                    .name(constituencyName).state(state).year(2024)
                                    .totalVoters(totalElectors).votesCast(votesPolled)
                                    .status(ConstituencyStatus.DECLARED).build()));
                    if (!isNew) {
                        con.setTotalVoters(totalElectors);
                        con.setVotesCast(votesPolled);
                        constituencyRepo.save(con);
                    } else {
                        constituenciesCreated++;
                    }
                    constituencies.put(key, con);
                }
            }

            // Pass 3: insert candidates
            Map<String, List<Candidate>> byConstituency = new LinkedHashMap<>();
            int rowNum = 1;
            for (CSVRecord r : records) {
                rowNum++;
                try {
                    String stateName        = r.get("state").trim();
                    String constituencyName = r.get("constituency").trim();
                    String candidateName    = r.get("candidate").trim();
                    String partyAbbr        = r.get("party_abbr").trim();
                    long   votes            = Long.parseLong(r.get("votes").trim());
                    String key              = stateName + "|" + constituencyName;

                    Constituency con   = constituencies.get(key);
                    Party        party = parties.get(partyAbbr);

                    Candidate c = candidateRepo.save(Candidate.builder()
                            .name(candidateName).party(party).constituency(con)
                            .election(election).voteCount(votes).winner(false).margin(0L).build());
                    byConstituency.computeIfAbsent(key, k -> new ArrayList<>()).add(c);
                    candidatesCreated++;
                } catch (Exception ex) {
                    errors.add(IngestResultDto.IngestError.builder().row(rowNum).message(ex.getMessage()).build());
                }
            }

            // Pass 4: determine winners
            for (List<Candidate> group : byConstituency.values()) {
                group.sort(Comparator.comparingLong(Candidate::getVoteCount).reversed());
                Candidate winner   = group.get(0);
                Candidate runnerUp = group.size() > 1 ? group.get(1) : winner;
                winner.setWinner(true);
                winner.setMargin(winner.getVoteCount() - runnerUp.getVoteCount());
                candidateRepo.save(winner);
            }

            // Pass 5: upsert turnout
            for (Map.Entry<String, Constituency> e : constituencies.entrySet()) {
                Constituency con = e.getValue();
                if (!turnoutRepo.existsByConstituencyIdAndElectionId(con.getId(), election.getId())) {
                    double pct = con.getTotalVoters() > 0
                            ? (con.getVotesCast() * 100.0 / con.getTotalVoters()) : 0.0;
                    turnoutRepo.save(Turnout.builder().constituency(con).election(election)
                            .votesPolled(con.getVotesCast()).turnoutPct(pct).build());
                }
            }
        }

        evictCaches();

        return IngestResultDto.builder()
                .rowsProcessed(candidatesCreated)
                .partiesCreated(partiesCreated)
                .statesCreated(statesCreated)
                .constituenciesCreated(constituenciesCreated)
                .candidatesCreated(candidatesCreated)
                .errors(errors)
                .build();
    }

    private void evictCaches() {
        cacheManager.getCacheNames().forEach(name -> {
            var cache = cacheManager.getCache(name);
            if (cache != null) cache.clear();
        });
    }
}

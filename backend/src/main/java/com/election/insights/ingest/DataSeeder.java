package com.election.insights.ingest;

import com.election.insights.model.entity.*;
import com.election.insights.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final PartyRepository        partyRepo;
    private final StateRepository        stateRepo;
    private final ElectionRepository     electionRepo;
    private final ConstituencyRepository constituencyRepo;
    private final CandidateRepository    candidateRepo;
    private final TurnoutRepository      turnoutRepo;

    @Override
    @Transactional
    public void run(String... args) {
        if (partyRepo.count() > 0) {
            log.info("Seed data already present — skipping.");
            return;
        }

        ClassPathResource csv = new ClassPathResource("seed/results-2024.csv");
        if (!csv.exists()) {
            log.warn("Seed CSV not found at classpath:seed/results-2024.csv — skipping seed.");
            return;
        }

        try (Reader reader = new InputStreamReader(csv.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .build()
                     .parse(reader)) {

            Map<String, State>        states         = new HashMap<>();
            Map<String, Party>        parties        = new HashMap<>();
            Map<String, Constituency> constituencies = new HashMap<>();

            Election election = electionRepo.findByYearAndType(2024, "general")
                    .orElseGet(() -> electionRepo.save(
                            Election.builder().year(2024).type("general").build()));

            List<CSVRecord> records = parser.getRecords();

            // Pass 1: states + parties
            for (CSVRecord r : records) {
                String stateName  = r.get("state").trim();
                String partyAbbr  = r.get("party_abbr").trim();
                String partyName  = r.get("party").trim();
                String partyColor = r.get("party_color").trim();

                if (!states.containsKey(stateName)) {
                    String code = stateName.substring(0, Math.min(2, stateName.length())).toUpperCase();
                    State state = stateRepo.findByName(stateName).orElseGet(() ->
                            stateRepo.save(State.builder().name(stateName).code(code).build()));
                    states.put(stateName, state);
                }

                if (!parties.containsKey(partyAbbr)) {
                    Party party = partyRepo.findByAbbreviation(partyAbbr).orElseGet(() ->
                            partyRepo.save(Party.builder()
                                    .name(partyName)
                                    .abbreviation(partyAbbr)
                                    .colorHex(partyColor)
                                    .build()));
                    parties.put(partyAbbr, party);
                }
            }

            // Pass 2: constituencies
            for (CSVRecord r : records) {
                String stateName       = r.get("state").trim();
                String constituencyName = r.get("constituency").trim();
                long   totalElectors   = Long.parseLong(r.get("total_electors").trim());
                long   votesPolled     = Long.parseLong(r.get("votes_polled").trim());
                String key             = stateName + "|" + constituencyName;

                if (!constituencies.containsKey(key)) {
                    State state = states.get(stateName);
                    Constituency con = constituencyRepo
                            .findByStateIdAndNameAndYear(state.getId(), constituencyName, 2024)
                            .orElseGet(() -> constituencyRepo.save(Constituency.builder()
                                    .name(constituencyName)
                                    .state(state)
                                    .year(2024)
                                    .totalVoters(totalElectors)
                                    .votesCast(votesPolled)
                                    .status(ConstituencyStatus.DECLARED)
                                    .build()));
                    constituencies.put(key, con);
                }
            }

            // Pass 3: candidates (all with winner=false initially)
            Map<String, List<Candidate>> candidatesByConstituency = new LinkedHashMap<>();
            for (CSVRecord r : records) {
                String stateName       = r.get("state").trim();
                String constituencyName = r.get("constituency").trim();
                String candidateName   = r.get("candidate").trim();
                String partyAbbr       = r.get("party_abbr").trim();
                long   votes           = Long.parseLong(r.get("votes").trim());
                String key             = stateName + "|" + constituencyName;

                Constituency con   = constituencies.get(key);
                Party        party = parties.get(partyAbbr);

                Candidate candidate = candidateRepo.save(Candidate.builder()
                        .name(candidateName)
                        .party(party)
                        .constituency(con)
                        .election(election)
                        .voteCount(votes)
                        .winner(false)
                        .margin(0L)
                        .build());

                candidatesByConstituency.computeIfAbsent(key, k -> new ArrayList<>()).add(candidate);
            }

            // Pass 4: determine winners and compute margins
            for (Map.Entry<String, List<Candidate>> entry : candidatesByConstituency.entrySet()) {
                List<Candidate> group = entry.getValue();
                group.sort(Comparator.comparingLong(Candidate::getVoteCount).reversed());

                Candidate winner   = group.get(0);
                Candidate runnerUp = group.get(1);
                long margin = winner.getVoteCount() - runnerUp.getVoteCount();

                winner.setWinner(true);
                winner.setMargin(margin);
                candidateRepo.save(winner);
            }

            // Pass 5: insert turnout rows
            for (Map.Entry<String, Constituency> entry : constituencies.entrySet()) {
                Constituency con = entry.getValue();
                if (!turnoutRepo.existsByConstituencyIdAndElectionId(con.getId(), election.getId())) {
                    double pct = con.getTotalVoters() > 0
                            ? (con.getVotesCast() * 100.0 / con.getTotalVoters())
                            : 0.0;
                    turnoutRepo.save(Turnout.builder()
                            .constituency(con)
                            .election(election)
                            .votesPolled(con.getVotesCast())
                            .turnoutPct(pct)
                            .build());
                }
            }

            log.info("Seeded {} states, {} parties, {} constituencies, {} candidates",
                    states.size(), parties.size(), constituencies.size(),
                    candidatesByConstituency.values().stream().mapToInt(List::size).sum());

        } catch (Exception e) {
            log.error("Seed failed: {}", e.getMessage(), e);
        }
    }
}

package com.election.insights.service;

import com.election.insights.dto.*;
import com.election.insights.model.entity.*;
import com.election.insights.repository.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ElectionQueryService {

    private final ElectionRepository     electionRepo;
    private final CandidateRepository    candidateRepo;
    private final ConstituencyRepository constituencyRepo;
    private final TurnoutRepository      turnoutRepo;
    private final StateRepository        stateRepo;
    private final PartyRepository        partyRepo;

    // ---- elections list ----

    public List<ElectionDto> listElections() {
        return electionRepo.findAll().stream()
                .map(e -> ElectionDto.builder().id(e.getId()).year(e.getYear()).type(e.getType()).build())
                .toList();
    }

    // ---- summary ----

    public ElectionSummaryDto getSummary(Long electionId) {
        requireElection(electionId);

        List<Candidate> winners = candidateRepo.findByElectionId(electionId).stream()
                .filter(Candidate::isWinner).toList();

        long totalSeats = winners.size();
        long totalVotes = candidateRepo.findByElectionId(electionId).stream()
                .mapToLong(Candidate::getVoteCount).sum();

        // leading party by seat count
        Map<String, long[]> partyStats = new LinkedHashMap<>();
        for (Candidate w : winners) {
            String abbr = w.getParty().getAbbreviation();
            partyStats.computeIfAbsent(abbr, k -> new long[]{0, 0});
            partyStats.get(abbr)[0]++;
            partyStats.get(abbr)[1] = w.getParty().getColorHex().hashCode(); // placeholder
        }

        // we need colorHex — load via party map
        Map<String, Party> partyByAbbr = new HashMap<>();
        winners.forEach(w -> partyByAbbr.put(w.getParty().getAbbreviation(), w.getParty()));

        String leadingAbbr = partyStats.entrySet().stream()
                .max(Comparator.comparingLong(e -> e.getValue()[0]))
                .map(Map.Entry::getKey).orElse("N/A");

        Party leadingPartyEntity = partyByAbbr.get(leadingAbbr);
        LeadingPartyDto leadingParty = LeadingPartyDto.builder()
                .abbr(leadingAbbr)
                .seats(partyStats.getOrDefault(leadingAbbr, new long[]{0})[0])
                .colorHex(leadingPartyEntity != null ? leadingPartyEntity.getColorHex() : "#808080")
                .build();

        double avgTurnout = turnoutRepo.findAll().stream()
                .filter(t -> t.getElection().getId().equals(electionId))
                .mapToDouble(Turnout::getTurnoutPct)
                .average().orElse(0.0);

        return ElectionSummaryDto.builder()
                .totalSeats(totalSeats)
                .totalVotes(totalVotes)
                .leadingParty(leadingParty)
                .avgTurnoutPct(Math.round(avgTurnout * 100.0) / 100.0)
                .build();
    }

    // ---- party tally ----

    public List<PartyTallyDto> getPartyTally(Long electionId) {
        requireElection(electionId);

        List<Candidate> all     = candidateRepo.findByElectionId(electionId);
        long            total   = all.stream().mapToLong(Candidate::getVoteCount).sum();

        Map<String, Party>    partyByAbbr  = new HashMap<>();
        Map<String, Long>     seats        = new HashMap<>();
        Map<String, Long>     votes        = new HashMap<>();

        for (Candidate c : all) {
            String abbr = c.getParty().getAbbreviation();
            partyByAbbr.put(abbr, c.getParty());
            votes.merge(abbr, c.getVoteCount(), Long::sum);
            if (c.isWinner()) seats.merge(abbr, 1L, Long::sum);
        }

        return partyByAbbr.entrySet().stream()
                .map(e -> {
                    Party p = e.getValue();
                    long s  = seats.getOrDefault(e.getKey(), 0L);
                    long v  = votes.getOrDefault(e.getKey(), 0L);
                    return PartyTallyDto.builder()
                            .partyAbbr(p.getAbbreviation())
                            .partyName(p.getName())
                            .colorHex(p.getColorHex())
                            .seats(s)
                            .voteShare(total > 0 ? Math.round(v * 10000.0 / total) / 100.0 : 0.0)
                            .build();
                })
                .sorted(Comparator.comparingLong(PartyTallyDto::seats).reversed())
                .toList();
    }

    // ---- close contests ----

    public List<CloseContestDto> getCloseContests(Long electionId, int limit) {
        requireElection(electionId);

        List<Constituency> constituencies = constituencyRepo.findAll();
        List<CloseContestDto> result = new ArrayList<>();

        for (Constituency con : constituencies) {
            List<Candidate> ranked = candidateRepo
                    .findByConstituencyIdAndElectionIdOrderByVoteCountDesc(con.getId(), electionId);
            if (ranked.size() < 2) continue;

            Candidate winner   = ranked.get(0);
            Candidate runnerUp = ranked.get(1);
            long totalVotes    = ranked.stream().mapToLong(Candidate::getVoteCount).sum();
            long margin        = winner.getVoteCount() - runnerUp.getVoteCount();
            double marginPct   = totalVotes > 0 ? Math.round(margin * 10000.0 / totalVotes) / 100.0 : 0.0;

            result.add(CloseContestDto.builder()
                    .constituencyId(con.getId())
                    .constituencyName(con.getName())
                    .state(con.getState().getName())
                    .winnerName(winner.getName())
                    .winnerParty(winner.getParty().getAbbreviation())
                    .winnerColor(winner.getParty().getColorHex())
                    .runnerUpName(runnerUp.getName())
                    .runnerUpParty(runnerUp.getParty().getAbbreviation())
                    .runnerUpColor(runnerUp.getParty().getColorHex())
                    .margin(margin)
                    .marginPct(marginPct)
                    .build());
        }

        result.sort(Comparator.comparingLong(CloseContestDto::margin));
        return result.stream().limit(limit).toList();
    }

    // ---- turnout ----

    public List<TurnoutDto> getTurnout(Long electionId) {
        requireElection(electionId);

        List<Turnout> all = turnoutRepo.findAll().stream()
                .filter(t -> t.getElection().getId().equals(electionId))
                .toList();

        Map<String, List<Turnout>> byState = all.stream()
                .collect(Collectors.groupingBy(t -> t.getConstituency().getState().getName()));

        return byState.entrySet().stream()
                .map(e -> {
                    List<Turnout> group = e.getValue();
                    double avg = group.stream().mapToDouble(Turnout::getTurnoutPct).average().orElse(0);
                    long   vp  = group.stream().mapToLong(Turnout::getVotesPolled).sum();
                    long   te  = group.stream().mapToLong(t -> t.getConstituency().getTotalVoters()).sum();
                    return TurnoutDto.builder()
                            .state(e.getKey())
                            .avgTurnoutPct(Math.round(avg * 100.0) / 100.0)
                            .totalVotesPolled(vp)
                            .totalElectors(te)
                            .build();
                })
                .sorted(Comparator.comparingDouble(TurnoutDto::avgTurnoutPct).reversed())
                .toList();
    }

    // ---- constituency result ----

    public ConstituencyResultDto getConstituencyResult(Long constituencyId, Long electionId) {
        Constituency con = constituencyRepo.findById(constituencyId)
                .orElseThrow(() -> new EntityNotFoundException("Constituency " + constituencyId + " not found"));
        requireElection(electionId);

        List<Candidate> ranked = candidateRepo
                .findByConstituencyIdAndElectionIdOrderByVoteCountDesc(constituencyId, electionId);

        long totalVotes = ranked.stream().mapToLong(Candidate::getVoteCount).sum();

        Optional<Turnout> turnout = turnoutRepo.findAll().stream()
                .filter(t -> t.getConstituency().getId().equals(constituencyId)
                          && t.getElection().getId().equals(electionId))
                .findFirst();

        List<CandidateResultDto> candidates = ranked.stream()
                .map(c -> CandidateResultDto.builder()
                        .name(c.getName())
                        .party(c.getParty().getAbbreviation())
                        .partyColor(c.getParty().getColorHex())
                        .votes(c.getVoteCount())
                        .voteShare(totalVotes > 0 ? Math.round(c.getVoteCount() * 10000.0 / totalVotes) / 100.0 : 0.0)
                        .isWinner(c.isWinner())
                        .build())
                .toList();

        return ConstituencyResultDto.builder()
                .constituencyId(con.getId())
                .name(con.getName())
                .state(con.getState().getName())
                .totalVotes(totalVotes)
                .turnoutPct(turnout.map(t -> Math.round(t.getTurnoutPct() * 100.0) / 100.0).orElse(0.0))
                .candidates(candidates)
                .build();
    }

    // ---- constituencies list (paginated) ----

    public Page<ConstituencyListItemDto> listConstituencies(
            Long electionId, String state, String party, String q, int page, int size) {
        requireElection(electionId);

        List<Candidate> winners = candidateRepo.findByElectionId(electionId).stream()
                .filter(Candidate::isWinner).toList();

        List<ConstituencyListItemDto> items = winners.stream()
                .filter(w -> q == null || q.isBlank()
                        || w.getConstituency().getName().toLowerCase().contains(q.toLowerCase()))
                .filter(w -> state == null || state.isBlank()
                        || w.getConstituency().getState().getName().equalsIgnoreCase(state))
                .filter(w -> party == null || party.isBlank()
                        || w.getParty().getAbbreviation().equalsIgnoreCase(party))
                .map(w -> {
                    List<Candidate> group = candidateRepo
                            .findByConstituencyIdAndElectionIdOrderByVoteCountDesc(
                                    w.getConstituency().getId(), electionId);
                    long total  = group.stream().mapToLong(Candidate::getVoteCount).sum();
                    long margin = group.size() >= 2
                            ? group.get(0).getVoteCount() - group.get(1).getVoteCount() : 0;
                    return ConstituencyListItemDto.builder()
                            .id(w.getConstituency().getId())
                            .name(w.getConstituency().getName())
                            .state(w.getConstituency().getState().getName())
                            .winnerName(w.getName())
                            .winnerParty(w.getParty().getAbbreviation())
                            .partyColor(w.getParty().getColorHex())
                            .totalVotes(total)
                            .margin(margin)
                            .build();
                })
                .sorted(Comparator.comparing(ConstituencyListItemDto::name))
                .toList();

        int start = Math.min(page * size, items.size());
        int end   = Math.min(start + size, items.size());
        return new PageImpl<>(items.subList(start, end), PageRequest.of(page, size), items.size());
    }

    // ---- states + parties (for dropdowns) ----

    public List<StateDto> listStates() {
        return stateRepo.findAll().stream()
                .map(s -> StateDto.builder().id(s.getId()).name(s.getName()).code(s.getCode()).build())
                .sorted(Comparator.comparing(StateDto::name))
                .toList();
    }

    public List<PartyDto> listParties() {
        return partyRepo.findAll().stream()
                .map(p -> PartyDto.builder()
                        .id(p.getId()).abbr(p.getAbbreviation())
                        .name(p.getName()).colorHex(p.getColorHex()).build())
                .sorted(Comparator.comparing(PartyDto::abbr))
                .toList();
    }

    // ---- heatmap ----

    public List<HeatmapItemDto> getHeatmap(Long electionId) {
        requireElection(electionId);

        List<Candidate> all = candidateRepo.findByElectionId(electionId);
        Map<Long, List<Candidate>> byConstituency = all.stream()
                .collect(Collectors.groupingBy(c -> c.getConstituency().getId()));

        return all.stream()
                .filter(Candidate::isWinner)
                .map(w -> {
                    List<Candidate> group = byConstituency
                            .getOrDefault(w.getConstituency().getId(), List.of())
                            .stream()
                            .sorted(Comparator.comparingLong(Candidate::getVoteCount).reversed())
                            .toList();
                    long total  = group.stream().mapToLong(Candidate::getVoteCount).sum();
                    long margin = group.size() >= 2
                            ? group.get(0).getVoteCount() - group.get(1).getVoteCount() : 0;
                    double pct  = total > 0 ? Math.round(margin * 10000.0 / total) / 100.0 : 0.0;
                    return HeatmapItemDto.builder()
                            .constituencyId(w.getConstituency().getId())
                            .constituencyName(w.getConstituency().getName())
                            .state(w.getConstituency().getState().getName())
                            .winnerParty(w.getParty().getAbbreviation())
                            .winnerColor(w.getParty().getColorHex())
                            .marginPct(pct)
                            .build();
                })
                .sorted(Comparator.comparing(HeatmapItemDto::state)
                        .thenComparing(HeatmapItemDto::constituencyName))
                .toList();
    }

    // ---- politicians ----

    public org.springframework.data.domain.Page<PoliticianListItemDto> searchPoliticians(
            String q, int page, int size) {

        List<com.election.insights.model.entity.Candidate> raw = (q == null || q.isBlank())
                ? candidateRepo.findAll()
                : candidateRepo.findByNameContainingIgnoreCaseOrderByName(q);

        Map<String, List<com.election.insights.model.entity.Candidate>> byName = raw.stream()
                .collect(Collectors.groupingBy(c -> c.getName().trim().toLowerCase()));

        List<PoliticianListItemDto> items = byName.values().stream()
                .map(group -> toPoliticianListItem(group))
                .sorted(Comparator.comparing(PoliticianListItemDto::name))
                .toList();

        int start = Math.min(page * size, items.size());
        int end   = Math.min(start + size, items.size());
        return new org.springframework.data.domain.PageImpl<>(
                items.subList(start, end),
                org.springframework.data.domain.PageRequest.of(page, size),
                items.size());
    }

    public PoliticianProfileDto getPoliticianProfile(String name) {
        List<com.election.insights.model.entity.Candidate> records =
                candidateRepo.findByNameIgnoreCaseOrderByElectionIdDesc(name);
        if (records.isEmpty())
            throw new EntityNotFoundException("Politician not found: " + name);
        return toPoliticianProfile(name, records);
    }

    private PoliticianListItemDto toPoliticianListItem(
            List<com.election.insights.model.entity.Candidate> group) {
        com.election.insights.model.entity.Candidate latest = group.get(0);
        int wins = (int) group.stream().filter(com.election.insights.model.entity.Candidate::isWinner).count();
        long total = group.stream().mapToLong(com.election.insights.model.entity.Candidate::getVoteCount).sum();
        return PoliticianListItemDto.builder()
                .name(latest.getName())
                .partyAbbr(latest.getParty().getAbbreviation())
                .partyName(latest.getParty().getName())
                .partyColor(latest.getParty().getColorHex())
                .totalElections(group.size())
                .wins(wins)
                .totalVotes(total)
                .latestConstituency(latest.getConstituency().getName())
                .latestState(latest.getConstituency().getState().getName())
                .build();
    }

    private PoliticianProfileDto toPoliticianProfile(
            String name, List<com.election.insights.model.entity.Candidate> records) {
        com.election.insights.model.entity.Candidate latest = records.get(0);
        int wins = (int) records.stream().filter(com.election.insights.model.entity.Candidate::isWinner).count();
        long totalVotes = records.stream().mapToLong(com.election.insights.model.entity.Candidate::getVoteCount).sum();

        List<PoliticianHistoryEntryDto> history = records.stream().map(c -> {
            List<com.election.insights.model.entity.Candidate> allInCon = candidateRepo
                    .findByConstituencyIdAndElectionIdOrderByVoteCountDesc(
                            c.getConstituency().getId(), c.getElection().getId());
            long totalInCon = allInCon.stream()
                    .mapToLong(com.election.insights.model.entity.Candidate::getVoteCount).sum();
            double share = totalInCon > 0
                    ? Math.round(c.getVoteCount() * 10000.0 / totalInCon) / 100.0 : 0.0;
            return PoliticianHistoryEntryDto.builder()
                    .electionId(c.getElection().getId())
                    .year(c.getElection().getYear())
                    .electionType(c.getElection().getType())
                    .constituencyId(c.getConstituency().getId())
                    .constituencyName(c.getConstituency().getName())
                    .state(c.getConstituency().getState().getName())
                    .voteCount(c.getVoteCount())
                    .winner(c.isWinner())
                    .margin(c.getMargin())
                    .voteSharePct(share)
                    .build();
        }).toList();

        return PoliticianProfileDto.builder()
                .name(latest.getName())
                .partyAbbr(latest.getParty().getAbbreviation())
                .partyName(latest.getParty().getName())
                .partyColor(latest.getParty().getColorHex())
                .totalElections(records.size())
                .wins(wins)
                .totalVotes(totalVotes)
                .latestConstituency(latest.getConstituency().getName())
                .latestState(latest.getConstituency().getState().getName())
                .history(history)
                .build();
    }

    // ---- helper ----

    private Election requireElection(Long id) {
        return electionRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Election " + id + " not found"));
    }
}

import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface ElectionDto { id: number; year: number; type: string; }
export interface LeadingParty { abbr: string; seats: number; colorHex: string; }
export interface ElectionSummary {
  totalSeats: number; totalVotes: number;
  leadingParty: LeadingParty; avgTurnoutPct: number;
}
export interface PartyTally {
  partyAbbr: string; partyName: string; colorHex: string;
  seats: number; voteShare: number;
}
export interface CloseContest {
  constituencyId: number; constituencyName: string; state: string;
  winnerName: string; winnerParty: string; winnerColor: string;
  runnerUpName: string; runnerUpParty: string; runnerUpColor: string;
  margin: number; marginPct: number;
}
export interface TurnoutRow {
  state: string; avgTurnoutPct: number;
  totalVotesPolled: number; totalElectors: number;
}
export interface CandidateResult {
  name: string; party: string; partyColor: string;
  votes: number; voteShare: number; isWinner: boolean;
}
export interface ConstituencyResult {
  constituencyId: number; name: string; state: string;
  totalVotes: number; turnoutPct: number;
  candidates: CandidateResult[];
}
export interface ConstituencyListItem {
  id: number; name: string; state: string;
  winnerName: string; winnerParty: string; partyColor: string;
  totalVotes: number; margin: number;
}
export interface Page<T> {
  content: T[]; totalElements: number;
  totalPages: number; number: number; size: number;
}
export interface StateDto  { id: number; name: string; code: string; }
export interface PartyDto  { id: number; abbr: string; name: string; colorHex: string; }
export interface HeatmapItem {
  constituencyId: number;
  constituencyName: string;
  state: string;
  winnerParty: string;
  winnerColor: string;
  marginPct: number;
}
export interface PoliticianHistoryEntry {
  electionId: number; year: number; electionType: string;
  constituencyId: number; constituencyName: string; state: string;
  voteCount: number; winner: boolean; margin: number; voteSharePct: number;
}
export interface PoliticianListItem {
  name: string; partyAbbr: string; partyName: string; partyColor: string;
  totalElections: number; wins: number; totalVotes: number;
  latestConstituency: string; latestState: string;
}
export interface PoliticianProfile extends PoliticianListItem {
  history: PoliticianHistoryEntry[];
}
export interface IngestResult {
  rowsProcessed: number; partiesCreated: number;
  statesCreated: number; constituenciesCreated: number;
  candidatesCreated: number;
  errors: { row: number; message: string }[];
}

@Injectable({ providedIn: 'root' })
export class ElectionService {
  private http = inject(HttpClient);
  private base = environment.apiBaseUrl;

  listElections(): Observable<ElectionDto[]> {
    return this.http.get<ElectionDto[]>(`${this.base}/elections`);
  }

  getSummary(electionId = 1): Observable<ElectionSummary> {
    return this.http.get<ElectionSummary>(`${this.base}/elections/${electionId}/summary`);
  }

  getPartyTally(electionId = 1): Observable<PartyTally[]> {
    return this.http.get<PartyTally[]>(`${this.base}/elections/${electionId}/party-tally`);
  }

  getCloseContests(electionId = 1, limit = 50): Observable<CloseContest[]> {
    return this.http.get<CloseContest[]>(
      `${this.base}/elections/${electionId}/close-contests`, { params: { limit } });
  }

  getTurnout(electionId = 1): Observable<TurnoutRow[]> {
    return this.http.get<TurnoutRow[]>(`${this.base}/elections/${electionId}/turnout`);
  }

  getConstituencyResult(id: number, electionId = 1): Observable<ConstituencyResult> {
    return this.http.get<ConstituencyResult>(
      `${this.base}/constituencies/${id}/result`, { params: { electionId } });
  }

  listConstituencies(
    electionId = 1,
    params: { state?: string; party?: string; q?: string; page?: number; size?: number }
  ): Observable<Page<ConstituencyListItem>> {
    let p = new HttpParams().set('page', params.page ?? 0).set('size', params.size ?? 20);
    if (params.q)     p = p.set('q', params.q);
    if (params.state) p = p.set('state', params.state);
    if (params.party) p = p.set('party', params.party);
    return this.http.get<Page<ConstituencyListItem>>(
      `${this.base}/elections/${electionId}/constituencies`, { params: p });
  }

  listStates(): Observable<StateDto[]> {
    return this.http.get<StateDto[]>(`${this.base}/states`);
  }

  listParties(): Observable<PartyDto[]> {
    return this.http.get<PartyDto[]>(`${this.base}/parties`);
  }

  getHeatmap(electionId = 1): Observable<HeatmapItem[]> {
    return this.http.get<HeatmapItem[]>(`${this.base}/elections/${electionId}/heatmap`);
  }

  searchPoliticians(params: { q?: string; page?: number; size?: number } = {}): Observable<Page<PoliticianListItem>> {
    let p = new HttpParams().set('page', params.page ?? 0).set('size', params.size ?? 20);
    if (params.q) p = p.set('q', params.q);
    return this.http.get<Page<PoliticianListItem>>(`${this.base}/politicians`, { params: p });
  }

  getPoliticianProfile(name: string): Observable<PoliticianProfile> {
    return this.http.get<PoliticianProfile>(`${this.base}/politicians/${encodeURIComponent(name)}`);
  }

  uploadResults(file: File, electionId = 1): Observable<IngestResult> {
    const form = new FormData();
    form.append('file', file);
    form.append('electionId', String(electionId));
    return this.http.post<IngestResult>(`${this.base}/admin/upload-results`, form);
  }
}

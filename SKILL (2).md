---
name: election-insights-builder
description: Build a full-stack election-insights web application (Spring Boot + PostgreSQL + Redis backend, Angular frontend) that transforms raw election data into intuitive dashboards. Use this skill whenever the user wants to build, scaffold, extend, or debug an election dashboard, voting results explorer, constituency analytics tool, party tally view, turnout map, winning podium, heatmap of vote shares, or live vote-counting feature — even if they don't explicitly say "election insights". Trigger this skill on phrases like "build the election app", "add a constituency page", "implement the heatmap", "wire up the dashboard", "ingest results CSV", or any feature request that follows this stack and domain. Follow the steps in the order given and stop after each step for the user to test before continuing.
---

# Election Insights Builder

A step-by-step skill for vibe-coding a full-stack election-insights web app in roughly 2–3 hours.

## Stack (fixed — do not substitute)

- **Backend**: Spring Boot 3.2+, Java 17, Maven, Spring Web, Spring Data JPA, Spring Data Redis, Spring Cache, Lombok, Apache Commons CSV, Bean Validation
- **Database**: PostgreSQL 15
- **Cache / Pub-Sub**: Redis 7
- **Frontend**: Angular 17+ (standalone components), Angular Material, ng2-charts (Chart.js)
- **Infra**: docker-compose for Postgres + Redis

If the user has already started the project, detect what's there before scaffolding — do not overwrite existing files without asking.

## Core principles for this build

1. **Hardcode election ID = 1 until the very end.** Parameterize last.
2. **One step at a time.** After completing a step, stop and tell the user what to test. Do not chain multiple steps in a single message.
3. **DTOs at the controller boundary**, never expose JPA entities directly.
4. **No business logic in controllers.** Service layer does the work.
5. **Aggregations belong in SQL** (JPQL or native), not Java loops over entity lists.
6. **Cache aggregate endpoints in Redis** with 60s TTL; evict on writes.
7. **Empty states matter.** Every page must render gracefully with zero rows.
8. **Demo-readiness > feature count.** A polished 6-feature app beats a broken 10-feature app.

## Domain model (canonical — use these exact names)

```
state(id, name, code)
party(id, name, abbr, color_hex)
election(id, year, type)
constituency(id, name, state_id → state.id, total_electors)
candidate(id, name, party_id → party.id, constituency_id → constituency.id,
          election_id → election.id, votes, is_winner)
turnout(id, constituency_id, election_id, votes_polled, turnout_pct)
         UNIQUE(constituency_id, election_id)
```

All `@ManyToOne` relations must be `fetch = LAZY`. Use Lombok `@Data`, `@NoArgsConstructor`, `@AllArgsConstructor` on entities. Use `@Builder` on DTOs.

## Required features (build in this order)

1. National scoreboard (summary + party tally)
2. Constituency detail (candidates ranked, winner highlighted, margin)
3. Close contests (smallest winning margins)
4. Turnout view (state-wise turnout %)
5. Constituencies list (searchable, filterable, paginated)
6. CSV upload (admin ingest)

## Optional features (build only if time remains, in this order)

7. Winning Podium (top-3 parties visualized as a 1st/2nd/3rd podium)
8. Constituency Heatmap (grid/map colored by winning party or margin intensity)
9. Live counting via SSE (Redis pub-sub → Server-Sent Events)

The user has explicitly flagged 7 and 8 as **optional but desired**. Do not start them until features 1–6 work end-to-end. When you do start them, build the podium before the heatmap (simpler, fewer dependencies).

---

## Step-by-step build

For each step: implement → run → tell the user exactly how to test → wait.

### Step 1 — Scaffolding (~15 min)

Create two sibling projects:

- `election-insights-api/` — Spring Boot 3.2, Java 17, Maven
- `election-insights-ui/` — Angular 17 standalone-components

Backend dependencies: Spring Web, Spring Data JPA, PostgreSQL Driver, Spring Data Redis, Spring Cache, Validation, Lombok, Apache Commons CSV (`org.apache.commons:commons-csv:1.10.0`).

Backend package structure under `com.electioninsights`:
`domain`, `repository`, `service`, `controller`, `dto`, `config`, `ingest`.

`application.yml`:
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/election_db
    username: postgres
    password: postgres
  jpa:
    hibernate.ddl-auto: update
    properties.hibernate.dialect: org.hibernate.dialect.PostgreSQLDialect
    open-in-view: false
  data.redis:
    host: localhost
    port: 6379
server.port: 8080
```

Add `WebMvcConfigurer` CORS allowing `http://localhost:4200` for `/api/**` with all methods + headers.

`docker-compose.yml` at project root:
- Postgres 15 (db `election_db`, user/pass `postgres/postgres`, port 5432)
- Redis 7-alpine on port 6379
- Both with named volumes

Angular: `ng new election-insights-ui --standalone --routing --style=scss`. Install `@angular/material`, `ng2-charts`, `chart.js`. Set `environment.apiBaseUrl = 'http://localhost:8080/api'`.

**Test**: `docker compose up -d`, then `./mvnw spring-boot:run` starts cleanly. `ng serve` shows the default Angular page at :4200.

### Step 2 — Domain entities + repositories (~10 min)

Create JPA entities matching the canonical schema above. Add Spring Data JPA repositories (empty interfaces extending `JpaRepository<Entity, Long>`) for each. Do not add query methods yet — wait until the service layer needs them.

`Turnout` must have a composite unique constraint:
```java
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"constituency_id","election_id"}))
```

**Test**: Restart the backend; Hibernate auto-creates the 6 tables in Postgres. Verify with `\dt` in psql.

### Step 3 — Seed data loader (~15 min)

Create `ingest/DataSeeder.java` as a `CommandLineRunner` that runs only if `partyRepository.count() == 0`.

It loads `src/main/resources/seed/results-2024.csv` with header columns (case-sensitive):
`state,constituency,candidate,party,party_abbr,party_color,votes,total_electors,votes_polled`

Use Apache Commons CSV with `CSVFormat.DEFAULT.withFirstRecordAsHeader()`.

Logic:
1. Dedupe and insert `State` rows by name (generate code from first 2 letters uppercase).
2. Dedupe and insert `Party` rows by abbr (use `party_color` for `color_hex`).
3. Insert one `Election` row: year=2024, type="general".
4. Dedupe and insert `Constituency` rows per (state, name), capture `total_electors`.
5. Insert all `Candidate` rows with `is_winner=false`.
6. Per constituency: find max votes, set that candidate's `is_winner=true`.
7. Per constituency: insert `Turnout` with `votes_polled` and `turnout_pct = votes_polled / total_electors * 100`.
8. Log totals: `Seeded N states, N parties, N constituencies, N candidates`.

**If the CSV is missing**: log a warning and skip — DO NOT fail startup.

If the user doesn't have a CSV, offer to generate a synthetic one with ~50 constituencies × 4–5 candidates each, with realistic Indian party names and colors (BJP `#FF9933`, INC `#19AAED`, AAP `#0066CC`, SP `#FF0000`, etc.). Place it at `src/main/resources/seed/results-2024.csv`.

**Test**: Restart backend. Logs show the seeded counts. `SELECT COUNT(*) FROM candidate;` returns expected number.

### Step 4 — Read APIs (~25 min)

Create `ElectionQueryService` and `ElectionController`. All endpoints return DTOs (never entities). Use JPQL with constructor expressions (`SELECT new com.electioninsights.dto.Foo(...)`) where possible.

Endpoints (all under `/api`):

| Method | Path | Returns |
|---|---|---|
| GET | `/elections` | `List<ElectionDto>` `{id, year, type}` |
| GET | `/elections/{id}/summary` | `{totalSeats, totalVotes, leadingParty:{abbr,seats,colorHex}, avgTurnoutPct}` |
| GET | `/elections/{id}/party-tally` | `List<{partyAbbr, partyName, colorHex, seats, voteShare}>` sorted by seats desc |
| GET | `/elections/{id}/close-contests?limit=20` | `List<{constituencyId, constituencyName, state, winnerName, winnerParty, winnerColor, runnerUpName, runnerUpParty, runnerUpColor, margin, marginPct}>` sorted by margin asc |
| GET | `/elections/{id}/turnout?groupBy=state` | `List<{state, avgTurnoutPct, totalVotesPolled, totalElectors}>` |
| GET | `/constituencies/{id}/result?electionId={eid}` | `{constituencyId, name, state, totalVotes, turnoutPct, candidates: [{name, party, partyColor, votes, voteShare, isWinner}]}` |
| GET | `/elections/{id}/constituencies?state=&party=&q=&page=&size=` | Paginated `{name, state, winnerName, winnerParty, partyColor, totalVotes, margin}` |

Return 404 with a clear message if the election or constituency doesn't exist. Validate path/query params with `@Validated`.

**Test**: Hit each endpoint with curl or Postman. Confirm JSON shape and that aggregations match the seed data.

### Step 5 — Redis caching (~10 min)

- Add `@EnableCaching` on the main app class.
- Create `config/RedisCacheConfig.java` with `RedisCacheManager` bean: default TTL 60s, `GenericJackson2JsonRedisSerializer` for values, `StringRedisSerializer` for keys.
- Annotate service methods for summary, party-tally, close-contests, turnout with `@Cacheable(value="<name>", key="#electionId")`.
- Add `POST /api/admin/cache/evict` → calls `cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear())`.

**Test**: First call to `/summary` is ~normal speed; second is faster. `KEYS *` in `redis-cli` shows cached entries.

### Step 6 — CSV upload (~15 min)

Extract the seeder's parsing into `ResultsIngestService` (constructor-inject repos).

`POST /api/admin/upload-results` accepts `multipart/form-data` with `file` (CSV) and `electionId` (form field, defaults to 1).

- Reject files > 5 MB → 413.
- Validate headers exactly match the canonical 9 columns.
- Upsert parties/states/constituencies (don't duplicate).
- Insert candidates + turnout for the given election.
- Recompute `is_winner` for affected constituencies.
- Evict all caches.
- Response: `{rowsProcessed, partiesCreated, statesCreated, constituenciesCreated, candidatesCreated, errors: [{row, message}]}`.

**Test**: Upload a small CSV via Postman, verify rows inserted and `/summary` reflects the new data after cache eviction.

### Step 7 — Angular shell + service (~15 min)

Routes: `/dashboard` (default), `/constituencies`, `/constituency/:id`, `/insights`, `/admin`.

`src/app/core/election.service.ts`: typed methods for every backend endpoint using `HttpClient`. Define TS interfaces matching the DTOs exactly.

`AppComponent`: `MatToolbar` with router-link nav, `<router-outlet>` below.

Add `provideHttpClient()`, `provideAnimations()`, `provideRouter()` in `main.ts`. Register `BaseChartDirective` from ng2-charts where used (standalone import).

Global `HttpInterceptorFn` showing `MatSnackBar` on 4xx/5xx.

**Test**: All routes resolve, nav links work, no console errors.

### Step 8 — Dashboard page (~20 min)

`DashboardComponent` at `/dashboard`:

- Top row: 4 stat cards from `/summary`: Total Seats, Total Votes (formatted with commas), Leading Party (show abbr + color chip), Avg Turnout %.
- Middle: horizontal bar chart of party seats from `/party-tally`. Use each party's `colorHex` for its bar.
- Bottom: sortable `MatTable` columns: Party (with colored chip) / Seats / Vote Share %.
- OnPush change detection.
- Loading skeleton (not spinner) while data loads.
- Empty state card with friendly message if no election.

Election ID hardcoded to 1.

**Test**: Open `/dashboard`, see all three sections populated.

### Step 9 — Constituency detail + Insights (~25 min)

`ConstituencyDetailComponent` at `/constituency/:id`:
- Header: constituency name, state, turnout % badge, total votes.
- Horizontal bar chart: candidates ranked by votes, bar colors from party color, winner bar gets a 🏆 prefix and bolder label.
- Below: `MatTable` of all candidates with name, party chip, votes, vote share %.

`InsightsComponent` at `/insights`:
- Title: "Closest Contests"
- `MatTable` with columns: rank, constituency (router-link to detail), state, winner (name + party chip), runner-up (name + party chip), margin (number), margin % (with subtle warning color if < 1%).
- Tooltip on margin header: "Margin = winner votes − runner-up votes".

Create reusable `<app-party-chip>` standalone component: rounded pill, party color background, white/black text auto-contrast, party abbr inside.

**Test**: Navigate from a close-contest row to the constituency detail; verify chart and table.

### Step 10 — Constituencies list (~15 min)

`ConstituenciesListComponent` at `/constituencies`:
- Search input (debounced 300ms) → query param `q`.
- State dropdown (populated from a new `GET /api/states` endpoint).
- Party dropdown (populated from a new `GET /api/parties` endpoint).
- `MatTable` with pagination (Material paginator) hitting the paginated constituencies endpoint.
- Row click → constituency detail.

Add the two new backend endpoints (simple `findAll` mapped to `{id,name}`/`{id,abbr,name,colorHex}` DTOs).

**Test**: Search "Mumbai", filter by state, paginate, click row.

### Step 11 — CSV upload UI (~10 min)

`AdminComponent` at `/admin`:
- File input (accept `.csv`).
- Election ID input (default 1).
- Upload button calls `/api/admin/upload-results`.
- Show response summary in a `MatCard`; on success show a green check and "Refresh dashboards" link.

**Test**: Upload the same seed CSV, see counts in response, verify dashboard refreshes.

### Step 12 — Polish (~15 min)

- Loading skeletons (not spinners) on every page.
- Empty states everywhere.
- Responsive: stat cards stack on mobile, tables become scrollable.
- Page title and favicon: "Election Insights".
- Footer with "Data as of <electionYear>".
- Color-contrast check on party chips.

**Test**: Open in mobile view (Chrome devtools), confirm nothing breaks.

---

## Optional feature: Winning Podium

Build this **only after steps 1–12 are complete**.

A visual 1st/2nd/3rd podium showing the top-3 parties by seats. Iconic and demo-friendly.

### Backend
Reuse `/api/elections/{id}/party-tally`. No new endpoint needed — frontend slices the top 3.

### Frontend
Create `PodiumComponent` (standalone) and embed it on `/dashboard` between the stat cards and the bar chart.

Layout (CSS Grid, 3 columns):
- Column heights: 1st = 200px, 2nd = 150px, 3rd = 110px.
- Center column is 1st place (taller, on top), left is 2nd, right is 3rd (Olympic style).
- Each column: a colored block (party color background) with party abbr in large white text and seats below; above each block, a medal emoji (🥇🥈🥉) and the party full name.
- Animate the blocks rising from 0 to their target height on load (CSS keyframes, 600ms ease-out, staggered by 100ms per position).
- Handle the edge case of fewer than 3 parties (render only what's available).

Make it pure CSS — no chart library needed. Use `flex-end` alignment so blocks anchor to a common baseline.

**Test**: Reload `/dashboard`; podium animates in; top-3 parties show with correct colors.

---

## Optional feature: Constituency Heatmap

Build this **only after the podium is done**.

A grid of small colored cells, one per constituency, colored by winning party. Hovering shows constituency + winner + margin. Clicking navigates to the detail page.

### Backend
New endpoint:
```
GET /api/elections/{id}/heatmap
→ List<{
    constituencyId, constituencyName, state,
    winnerParty, winnerColor, marginPct
  }>
```
Single JPQL query returning all winners for the election. Cache with `@Cacheable` (60s TTL).

### Frontend
`HeatmapComponent` on a new route `/heatmap`. Add a nav link.

Two view modes (toggle group at top):
1. **Party mode**: each cell filled with that constituency's `winnerColor`.
2. **Margin mode**: each cell filled with a single hue (say party color), but opacity scaled by `marginPct`: tighter margin = more transparent (closer to white). This makes safe seats pop and marginals fade.

Layout: CSS Grid with `grid-template-columns: repeat(auto-fill, minmax(28px, 1fr))`, gap 2px, cells 28×28px square (`aspect-ratio: 1`). Group cells by state with a small state label above each group.

Each cell:
- Background = winner color (or transparency-scaled in margin mode).
- `mat-tooltip` showing `{constituency} — {winner} ({party}) • margin {marginPct}%`.
- Click → router-link to `/constituency/{id}`.
- Hover: 2px solid black outline, slight scale(1.15) transform.

Add a legend below the grid: a row of color swatches for the top-5 parties with their abbr, plus an "Other" swatch.

Performance: with up to ~543 constituencies (full Lok Sabha), pure DOM is fine — don't over-engineer with virtual scrolling. Use OnPush + `trackBy: id` on the grid.

**Test**: `/heatmap` shows a colorful grid grouped by state. Toggle between party and margin modes. Hover a cell → tooltip. Click → detail page.

---

## Optional feature: Live counting via SSE

Build last, only if substantial time remains.

### Backend
- `LiveCountingService` with `start(constituencyId)` and `stop(constituencyId)`.
- On start: spawn a `ScheduledExecutorService` that every 2s for 20 rounds picks a random redistribution of votes across candidates (drift by ±2% per round, sum constant) and publishes a JSON message to Redis channel `live-count:{constituencyId}`.
- `SseController` exposes `GET /api/live/constituency/{id}/stream` returning `SseEmitter`. Subscribe to the Redis channel via `RedisMessageListenerContainer`, forward messages to the emitter.
- `POST /api/live/constituency/{id}/start` and `/stop` for control.

### Frontend
- On constituency detail, add a "Live" toggle (Material slide-toggle).
- When ON: open `new EventSource(...)`, update the chart's dataset in place (Chart.js animations enabled), show a pulsing red dot beside "LIVE".
- When OFF: close the EventSource, call `/stop`.

**Test**: Toggle Live on; chart bars wiggle every 2s; toggle off; updates stop.

---

## Common pitfalls — read before coding each step

- **CORS errors**: forgot the `WebMvcConfigurer` or didn't include `/api/**` pattern.
- **`LazyInitializationException`**: returning entities instead of DTOs from the controller. Always map to DTOs in the service.
- **Cache not refreshing after upload**: forgot to call cache eviction at the end of `ResultsIngestService`.
- **Chart bars all same color**: Chart.js needs `backgroundColor` as an *array* (one color per bar), not a single string.
- **Angular Material standalone import missing**: each `MatX` module needs to be imported in the component's `imports: []` array — there's no `app.module.ts`.
- **`open-in-view: true` (default)**: keeps sessions open across the view layer and hides lazy-loading bugs. Set to `false` so problems surface early.
- **ng2-charts**: requires `BaseChartDirective` imported in the component's `imports` and `Chart.register(...registerables)` called once at bootstrap.
- **Postgres `jsonb` vs `json`**: don't use either here — stick to normalized columns.
- **Heatmap rendering 500+ cells with Angular animations**: disable animations on the heatmap component (`@Component({..., animations: []})`) and keep `OnPush`.

## Communication protocol

- After completing a numbered step, post: "Step N done. Test by: …". Wait for the user's confirmation before starting Step N+1.
- If a step takes more than ~3 tool calls, summarize progress mid-stream so the user can interject.
- When the user reports a bug, ask for the exact error text before guessing.
- Never silently skip a step. If you can't do something (e.g., no CSV provided), say so and offer the synthetic-data fallback.
- Don't add features the user didn't ask for. If you think one would help, suggest it in a single sentence and let them decide.

## When to stop

Stop and hand back to the user when:
- All required features (1–6) are demo-ready, OR
- The user says they want to ship/demo what's there, OR
- A blocker requires their input (missing data, design decision, credentials).

Optional features (podium, heatmap, live SSE) are bonuses — never sacrifice the polish of required features to start one.

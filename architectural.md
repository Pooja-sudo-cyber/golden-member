# Golden Member Service: Architecture

Run steps, assumptions, data issues, cuts and the scaling note are in [README.md](README.md).

---

## API

In the default profile, `/v1` endpoints need a bearer token and the tenant comes from that token. The optional local `demo` profile skips bearer tokens, uses a fixed `cbchp` tenant and `Alvarez R.` care-manager identity, and rejects non-loopback clients. Never enable it on a shared or deployed service. Member keys, names and phones go in request bodies, never in paths or query strings. Paths carry only opaque IDs.

The interactive API explorer is served at `/swagger-ui/index.html`; its OpenAPI document is at `/v3/api-docs`. Swagger UI is public in both profiles. Authorize with a configured bearer token in the default profile; local demo requests need no token.

| Method | Path | Purpose |
|---|---|---|
| POST | `/v1/ingest/members` | Ingest one member export page |
| POST | `/v1/ingest/claims` | Ingest recent claims |
| POST | `/v1/members/lookup` | `{ "memberKey": "..." }` → golden record |
| POST | `/v1/members/search` | Filters: name, risk level, gap |
| GET | `/v1/worklist` | Call list for the care manager the agent acts for (from the token), most open gaps first; one entry per phone number |
| GET | `/v1/exports/csv` | Download eligible tenant golden records as a minimum-necessary CSV |
| POST | `/v1/members/{goldenId}/outcomes` | Persist an outreach outcome |
| POST | `/v1/merges/{mergeId}/undo` | Reverse a merge |
| GET | `/actuator/health/liveness`, `/actuator/health/readiness` | Health and readiness |
| GET | `/admin/status` | Minimal status view: ingest runs, counts, and merge IDs (for undo) |

---

## How it works

### Pipeline

```mermaid
flowchart LR
  subgraph SRC["Sources"]
    F["Member pages"]
    C["Claims file"]
  end

  subgraph ING["Ingest path (admin token)"]
    A1["Auth filter: tenant"]
    V["Validator"]
    H["Hasher: SHA-256"]
    D{"Seen before?"}
    N["Cleaner / normaliser"]
    M["Matcher: merge rule"]
    G["Golden builder"]
  end

  subgraph STORE["In-memory store (per tenant)"]
    SR[("Source records")]
    ML[("Merge log")]
    GR[("Golden records")]
    CL[("Claims")]
    OC[("Outcomes")]
    IR[("Ingest runs")]
  end

  subgraph READ["Query path (care manager token)"]
    A2["Auth filter: tenant + care manager"]
    P["Privacy filter"]
    L["Lookup"]
    S["Search"]
    W["Worklist"]
    O["Record outcome"]
  end

  F --> A1
  C --> A1
  A1 --> V
  V -.->|invalid: count, discard| IR
  V -->|valid| H
  H --> D
  D -.->|duplicate: count, discard| IR
  D -->|new member record| SR
  D -->|new claim| CL
  SR --> N
  N --> M
  M -->|merge decision| ML
  M --> G
  ML -->|rebuild after undo| G
  CL -.->|possibly closed flag| G
  G --> GR

  AG["Care manager's agent"] --> A2
  A2 --> P
  GR --> P
  P --> L
  P --> S
  P --> W
  P --> O
  O --> OC
  OC -.->|newer contact| G

  ADM["Admin"] --> STV["Status view"]
  IR --> STV
  ADM --> U["Undo merge"]
  U --> ML
```

**Flow notes**
- **Ingest:** upload → validate → hash → skip if seen → store raw → clean → match → rebuild golden.
- **Cleaning:** on a copy after storing; raw stays as received.
- **Duplicates:** same tenant + member_key + hash = no-op (claims too).
- **Merge:** all match fields agree, else stay separate.
- **Undo:** mark reversed, block re-merge, rebuild each side from its raw rows.
- **Ordering:** newest event time wins, not arrival.
- **Claims:** only flag a gap *possibly closed*.
- **Read:** authenticated caller (or the fixed local-demo identity) → privacy filter → lookup / search / worklist.
- **Privacy:** consented, living, own members only.
- **Outcome:** stored; updates last contact if newer.
- **Status:** counts from every ingest run.

| Stage | Component | Responsibility |
|---|---|---|
| 1 | Auth filter | Resolve token to tenant (and care manager on the query path); reject with `401`/`403` |
| 2 | Validator | Check required fields and enums; count rejects and unknown fields |
| 3 | Hasher + dedup | Skip any record already seen (same tenant, member_key, content hash) |
| 4 | Source record store | Keep every new record unchanged; never edited, so merges can be undone |
| 5 | Cleaner / normaliser | Clean a copy of each stored record (see *Data cleaning*); the raw row is never changed |
| 6 | Matcher | Apply the strict merge rule; write each decision to the merge log |
| 7 | Golden builder | Rebuild affected golden records; newest event time wins; attach claim flags |
| 8 | Privacy filter | Only consented, living members of the caller's care manager leave the service |
| 9 | Lookup / Search / Worklist | Serve records with the shared sort order; worklist groups by phone |
| 10 | Outcomes | Store outreach results; update last contact if newer |
| 11 | Status view | Show ingest runs and counts from the run log |

GitHub renders the diagram above. Each box maps to one Spring component (`@RestController`, `@Service` or store class).

### Data cleaning
Runs on a **copy** after the raw record is stored. The hash is taken on the raw record, so cleaning rules can change without breaking replay detection.

| Field | Cleaning |
|---|---|
| All text | Trim spaces; empty string → null |
| `member_key` | Trim, upper-case |
| Names | Display: as received. Match key: lower-case, accents and punctuation removed |
| `phone` | Digits only, e.g. `(909) 555-0166` → `9095550166` |
| `last_contact_at` | Parsed with its offset, stored in UTC |
| `open_gaps` | Upper-case, de-duplicated, sorted |
| `risk_level`, `outreach_consent`, `last_contact_outcome` | Mapped to fixed values; unknown value → record rejected |
| `birth_year` | Must be 1900–current year, else rejected |
| `deceased_date` | Parsed as a date |

**Not cleaned, only reported:** shared phones and `sex` values that don't fit the first name. Changing them would be guessing.

### Idempotent ingest
- Each source record is kept unchanged, keyed by `(tenant, member_key, SHA-256 of canonical JSON)`.
- A resent record or page matches an existing key and is skipped. Replays cannot double-count or change a golden record.
- Each ingest call is logged as an ingest run with received, new, duplicate and rejected counts.
- **Push only:** exports are uploaded to `/v1/ingest/*` with a tenant admin token. The service does **not poll** the source API and makes **no retries** of its own (it makes no outbound calls). It only has to tolerate the **sources'** retries, which the content-hash key makes harmless.

### Out-of-order and late records
- All timestamps are normalised to UTC (the data mixes `Z`, `-05:00` and `-06:00`).
- Golden records are recomputed from their source rows. For each field, the row with the newest **event time** wins (`last_contact_at` in UTC, falling back to `snapshot_date`), not the newest arrival. Ties go to the later snapshot, then the later ingest sequence.
- Because of this, the same set of rows always gives the same result, in any arrival order.

### Merge rule
A wrong merge is worse than a missed one, so the rule is strict.

**Merge automatically only when all of these match:** last name, birth year, sex, phone, and first name (exact, or a pair in a fixed nickname list such as Raymond/Ray, Elizabeth/Liz, Margaret/Peggy).

**Borderline pairs are not merged.** For example, same name and birth year with a different phone, or a shared phone with unrelated first names. These are counted on the status view for human review.

**A shared phone alone is never a merge signal.** Households and caregivers share numbers.

**Explainable and reversible:**
- Every merge records the member keys, the rule and the fields that matched.
- Source rows are never changed, so undoing a merge rebuilds each record from its own rows.

### Undo merge
`POST /v1/merges/{mergeId}/undo` (admin token):
1. Mark the merge decision **reversed** (who, when). Nothing is deleted.
2. Add a **do-not-merge** entry for those member keys, so the matcher never re-merges them on the next ingest or replay.
3. Split the cluster: each side keeps only its own source records.
4. Rebuild each golden record from its own raw rows (newest event time wins).
5. The side with the earliest `member_key` keeps the golden ID; the other gets a new one.
6. Outcomes saved while merged stay on the original golden ID, marked *recorded while merged* for review. They are never copied to the other person.

Undoing twice is a no-op.

**What is stored to make undo possible**

| Store | Fields | Why |
|---|---|---|
| Source records | tenant, member_key, content hash, raw JSON, ingest run ID, sequence | Rebuild each side exactly as received |
| Cluster map | member_key → golden ID | Know which records form each person; split by moving keys |
| Merge log | merge ID, golden ID, member keys, rule version, matched fields, status (`active`/`reversed`), created at, reversed at/by | Explain the merge and find what to split |
| Do-not-merge list | pair of member keys, merge ID | Stop the matcher re-merging after undo |
| Outcomes | golden ID, result, time (UTC), *recorded while merged* flag | Keep outcomes from moving to the wrong person |

Golden records themselves are derived: they can always be rebuilt from source records and the cluster map.

### Consent
Per `metadata.json`: `revoked` means do not contact, and members with a `deceased_date` must not be contacted.
**Only members with `granted` consent and no `deceased_date` are ever exposed.** Lookup, search and the worklist all apply this filter; anyone else is answered exactly like a member that doesn't exist (no "exists but hidden" signal).
- **Revoked, unknown or deceased:** still kept as full golden records (so merges stay correct and a later consent change is picked up), but **never returned by the API**.
- **Why: privacy.** Exposing members who have not consented, or who have died, to agents or apps would disclose their health and contact data without permission. Agents get only what they need, and they only need members they are allowed to call. Opted-out members are not added, even for the measure-year deadline.
- If any merged source row says `revoked`, the golden record is `revoked`. Consent `granted` must come from the row with the newest event time.

### CSV export
`GET /v1/exports/csv` returns a tenant-scoped download built from merged golden records, never raw source rows. It reuses `GoldenRecordRepository` and the tenant from `CurrentCaller`; ingestion, merge behavior, and the golden-record schema do not change.

The [export controller](src/main/java/com/cbchp/golden/export/CsvExportController.java) returns UTF-8 CSV with a download filename and `no-store` caching. The existing default security chain requires an `ADMIN` bearer token. The local demo profile assigns its fixed demo identity without a token, but the demo filter accepts loopback clients only.

The [export service](src/main/java/com/cbchp/golden/export/CsvExportService.java) reuses the already-derived golden-record fields. A record is eligible only when `consent == GRANTED`, `deceased == false`, a normalized phone number exists, and at least one gap is not marked `possiblyClosed`. The [golden-record builder](src/main/java/com/cbchp/golden/golden/GoldenRecordBuilder.java) already makes consent conservative across merged source rows, carries deceased status forward, and uses claim evidence to set gap status.

The CSV contains only `phone_number`, `first_name`, `last_name`, `preferred_language`, and `open_gap_codes` (semicolon-separated). It omits internal IDs, birth year, risk, care-manager assignment, and unrelated source fields. CSV quoting and formula neutralization protect exported cell values.

After generating each CSV, the controller writes an audit event with the event type, tenant ID, and caller role. It intentionally excludes row counts and all member fields (including names, phone numbers, member/golden IDs, and gap codes), so the audit event contains no exported member data.

### Worklist
Only consented, living members are listed. Order, chosen to close the most gaps before measure-year end:
1. **Most open gaps first.** One call can close several gaps, and closed gaps move the Star rating. Gaps marked *possibly closed* by a claim don't count.
2. **Then highest risk:** Very High → High → Moderate → Low.
3. **Then longest since last contact:** never contacted first, then oldest `last_contact_at` (UTC).
4. **Then golden ID**, so the same data always gives the same order.


*Alternative considered:* risk first, then gaps. Rejected because it can put a one-gap Very High member ahead of a three-gap member, which closes fewer gaps before the deadline.
- **A care manager calls a number only once.** Members on that manager's list who share a phone are grouped into one call entry, ranked by its highest-priority member. Each person keeps their own gaps and outcome.
- Across different care managers, the same number can appear on each manager's list (lists are scoped per care manager).

### Outreach outcomes
- An outcome is stored per golden record: result and time in UTC.
- It updates the member's last contact if its event time is newer.

### Claims
- **Assumption:** claims sit alongside the golden record, not inside it.
- A recent claim that may relate to an open gap marks that gap *possibly closed*. It is never closed automatically.
- A missing claim is never treated as proof that a gap is open, because claims lag.

### Golden record fields exposed
Only for consented, living members. These are the fields an agent needs to decide whom to call:

- golden ID
- name
- preferred language
- phone
- risk level
- open gaps, with any *possibly closed* flag
- last contact time and outcome
- source member keys

**How results are sorted** (same rule everywhere, so the agent sees one consistent priority):
1. Most open gaps (excluding gaps marked *possibly closed*)
2. Highest risk level: Very High → High → Moderate → Low
3. Longest since last contact: never contacted first, then oldest `last_contact_at` (UTC)
4. Golden ID (stable tie-break)

- **Worklist:** phone groups are sorted by their highest-priority member; members inside a group use the same rule.
- **Search:** matching records use the same rule.
- **Lookup:** returns a single record, so no sorting.
- Within a record, open gaps are listed in a fixed order: open first, *possibly closed* last, then alphabetically by measure code.

### Security
- **Auth (default):** no login screen. Static bearer tokens are configured via environment variables; each maps to a tenant and a care manager. Separate admin tokens per tenant are used for ingest and `/admin/status`. A missing or unknown token gets `401`. Tokens never appear in URLs or logs.
- **Local demo profile:** activate with `mvn spring-boot:run -Dspring-boot.run.profiles=demo`; no token is needed in the browser or API. The service binds to `127.0.0.1`, uses the fixed `cbchp` tenant, and scopes member reads to `Alvarez R.`. This profile is for a developer's local machine only, not LAN access, shared hosts, or deployment.
- **Production:** replace the token list with the organisation's identity provider issuing short-lived signed tokens carrying tenant and care manager claims. The security filter stays the same. Session timeouts on shared workstations stay with the consuming apps.
- Every token is scoped to a tenant **and care manager**. Every read and write is filtered by tenant, and lookup, search, worklist and outcomes only return members assigned to the signed-in care manager. Another manager's member is answered as not found.
- Because access is already scoped to the caller, the care manager is **not returned** in the record: it would add nothing and only disclose staff assignments.
- Structured JSON logs contain only IDs, counts and timings. No PHI.

### Storage
**In-memory** (`ConcurrentHashMap` per tenant) for the demo. It keeps the service simple and fast to run. Data is lost on restart; see the scaling note.

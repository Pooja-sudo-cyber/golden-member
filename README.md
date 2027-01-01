# Golden Member Service

A Spring Boot service that idempotently ingests member exports into **per-tenant golden member records** and serves them through an API for care-gap agents.

**Deployed app:** [Swagger UI](https://golden-member-2.onrender.com/swagger-ui/index.html)

**Admin portal:** [Status page](https://golden-member-2.onrender.com/admin/status)

Design details (API, pipeline, cleaning, merge and undo, consent, worklist, security) are in [architectural.md](architectural.md).

---

## How to run

**Prerequisites:** Java 21 and Maven 3.9+, or Docker.

```bash
# Local
mvn spring-boot:run

# Local browser demo (no bearer tokens; accepts loopback clients only)
mvn spring-boot:run -Dspring-boot.run.profiles=demo

# Docker
docker build -t golden-member-service .
docker run -p 8080:8080 golden-member-service
```

The standard Docker image uses the authenticated default profile. For an explicit local-only, token-free container demo, build and run the separate image with host networking:

```bash
docker build -f Dockerfile.demo -t golden-member-service-demo .
docker run --rm --network host golden-member-service-demo
```

Open [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html). The demo filter accepts loopback clients only, so `--network host` is needed to preserve the loopback client address; do not publish this unauthenticated demo on a LAN or public interface. Docker Desktop may require host networking to be enabled; if unavailable, use the VS Code local demo launch configuration.

For the browser demo, open [http://localhost:8080/](http://localhost:8080/); it redirects to `/admin/status`. Demo mode uses a fixed `cbchp` tenant and an `Alvarez R.` care-manager identity, and skips bearer-token checks. Its filter rejects non-loopback clients, so it is for local demos only; never enable it on a shared or deployed service. The default profile keeps token authentication enabled.

In VS Code, start **Golden Member Service (local demo)** from **Run and Debug** to activate the no-token demo profile. Starting the default application configuration instead keeps bearer-token authentication enabled.

Use [Swagger UI](http://localhost:8080/swagger-ui/index.html) to explore and execute the API endpoints. In the default profile, click **Authorize** and enter a configured bearer token; in the local demo profile, no token is needed. The OpenAPI document is available at [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs).

### CSV export

`GET /v1/exports/csv` downloads a tenant-scoped CSV from merged golden records. It includes only phone number, first and last name when available, preferred language, and active open-gap codes. A record is included only when consent is `granted`, the member is not deceased, a phone number is present, and at least one gap is not marked possibly closed. In the local demo profile it is available without a token over loopback; the default profile requires an `ADMIN` bearer token.

The CSV columns are `phone_number`, `first_name`, `last_name`, `preferred_language`, and `open_gap_codes` (multiple codes separated by semicolons). Set a non-development `ADMIN_TOKEN` before enabling access on a deployed service.

Swagger UI groups the available endpoints by controller:

![Swagger UI showing the API controller groups and schemas](docs/images/swagger-ui-demo.png)

### Run the end-to-end flow in Swagger

Start the local demo profile first. In Swagger UI, expand an operation, click **Try it out**, fill in the request body or path parameter, and click **Execute**. Demo mode is scoped to the `cbchp` tenant and the `Alvarez R.` care manager.

1. **Ingest members** — call `POST /v1/ingest/members` once for each sample page. For each request, paste the **entire JSON file** into the request body; keep its top-level `data` array. Use [members_page_1.json](data/members_page_1.json), then [members_page_2.json](data/members_page_2.json), then [members_page_3.json](data/members_page_3.json). Each response summarizes that page's received, inserted, duplicate, and rejected records.
2. **Ingest claims** — call `POST /v1/ingest/claims` and paste the entire [recent_claims.json](data/recent_claims.json) file as the body.
3. **Check admin status** — execute `GET /admin/status`. The response is the HTML status page; confirm the counts and copy an `ACTIVE` merge ID from its merges table for the final step.
4. **Look up a member** — call `POST /v1/members/lookup` with this body:

   ```json
   {
     "memberKey": "SYN-M-476157"
   }
   ```

   Copy `goldenId` from the response. This sample member is granted consent and assigned to the demo care manager.
5. **Search members** — call `POST /v1/members/search` with:

   ```json
   {
     "name": "Dolores",
     "riskLevel": "High",
     "gap": "COL-E"
   }
   ```

6. **Record an outcome** — replace `{goldenId}` in `POST /v1/members/{goldenId}/outcomes` with the ID from the lookup response. Use this body; `contactedAt` is optional and defaults to now:

   ```json
   {
     "result": "reached"
   }
   ```

7. **Undo a merge** — call `POST /v1/merges/{mergeId}/undo`, replacing `{mergeId}` with an `ACTIVE` merge ID copied from the status page. This operation has no request body. Execute `GET /admin/status` again to see the merge marked reversed.

Example status page after sample ingestion, with two merges reversed and one still active:

![Admin status page showing ingest counts, runs, and merge statuses](docs/images/admin-status-demo.png)

The store is in memory. Restarting the app clears the data, so ingest the pages again before repeating the flow. Re-ingesting them without a restart is idempotent and reports duplicates.

### Load the sample data

Data is **pushed** to the service over HTTP. Nothing is loaded automatically at startup, and the service never fetches from the source API.

**1. Files.** The repo's `data/` folder holds the provided exports, unchanged:
`members_page_1.json`, `members_page_2.json`, `members_page_3.json`, `recent_claims.json`, and `metadata.json` (reference only, not ingested).

**2. Token.** In the default profile, ingest needs the tenant **admin** token (care-manager tokens are refused with `403`). Demo tokens are set as environment variables when the app starts:

```bash
export ADMIN_TOKEN=<value of the tenant admin token>
```

Token variables: `ADMIN_TOKEN`, and one per care manager: `CM_ALVAREZ_TOKEN`, `CM_GOMEZ_TOKEN`, `CM_JACKSON_TOKEN`, `CM_CHANDRA_TOKEN`, `CM_ITO_TOKEN`, `CM_FAROUK_TOKEN`. If unset, local `dev-*` defaults from `application.yml` are used and a warning is logged; set all of them before deploying.

**3. Upload.** Send each file as the request body, one request per file. Pages can go in any order:

```bash
for f in data/members_page_1.json data/members_page_2.json data/members_page_3.json; do
  curl -X POST localhost:8080/v1/ingest/members \
       -H "Authorization: Bearer $ADMIN_TOKEN" \
       -H "Content-Type: application/json" --data @"$f"
done

curl -X POST localhost:8080/v1/ingest/claims \
     -H "Authorization: Bearer $ADMIN_TOKEN" \
     -H "Content-Type: application/json" --data @data/recent_claims.json
```

Each call returns its ingest run summary: received, new, duplicate and rejected counts.

**4. Check.** In the default profile, open `/admin/status` with the admin token. In the local demo profile, just open `http://localhost:8080/`. Expected after the first load:
- 115 member source records, 0 rejected
- 112 golden records (3 nickname merges: Raymond/Ray Ashby, Elizabeth/Liz Abernathy, Margaret/Peggy Escobedo)
- 4 claims

**5. Replay check.** Run step 3 again. Every record is reported as **duplicate**, and the counts above do not change.

To load another tenant's exports, use that tenant's admin token; its data is kept separate. Restarting the app clears all data (in-memory store).

**Tests:** `mvn test` covers replay, out-of-order arrival, merge, undo, consent filtering (non-consented and deceased members never returned by lookup, search or worklist), care-manager scoping, tenant isolation and no PHI in logs.

---

## Assumptions

- `metadata.json` is the contract. Fields may be **added** without notice but are never renamed or removed.
  - An **unknown field** is kept in the raw source row, counted on the status view, and not exposed until mapped.
  - A record missing `member_key`, or with an unreadable timestamp, is rejected and counted.
- Event time for a record is `last_contact_at` in UTC; if it is missing, `snapshot_date` is used.
- Claims link to members through `member_key`.
- **The agent is software acting on behalf of one care manager**, not the care manager themself. It sees only that manager's members. A team-wide agent across managers is out of scope.
- **Auth:** the default profile requires static bearer tokens configured per tenant and care manager (e.g. `Alvarez R.`), plus one admin token per tenant. The optional local `demo` profile bypasses tokens, accepts only loopback clients, and uses the fixed `cbchp` tenant and `Alvarez R.` care-manager identity; never use it outside a local demo.
- A member's care manager is the value on the winning source row. If merged rows disagree, the newest event time wins.
- Any reported `deceased_date` in a cluster marks the golden record deceased (never exposed).
- No cover for absent care managers in this demo; reassignment happens upstream in the source data.

---

## Data issues found

| Issue | Handling |
|---|---|
| 115 members, no repeated `member_key`; duplicates appear under different keys | Merge rule |
| Nickname duplicates: Raymond/Ray Ashby, Elizabeth/Liz Abernathy, Margaret/Peggy Escobedo | Merged |
| Two Hiroshi Yarbrough (1948) records with different phone, language, risk and care manager | Not merged (borderline) |
| One phone number used by several unrelated members | Not a merge signal; single worklist entry |
| Mixed timezone offsets in `last_contact_at` | Normalised to UTC |
| 3 deceased members | Never exposed |
| 11 revoked and 28 unknown consent | Never exposed; only `granted` members are served |
| Claims are FLU, AWV and A1C-LAB, all "informational"; none directly closes COL-E, EED or GSD | A1C-LAB marks GSD *possibly closed* only |
| Margaret/Peggy Escobedo: same contact moment written as `12:24-06:00` and `13:24-05:00`, but different care managers | Times equal in UTC; tie broken by later snapshot, then later arrival, so one care manager wins deterministically |
| Some `sex` values don't fit the first name | Not corrected; only makes matching stricter |

---

## What I cut

- **Persistent database:** in-memory store only for the demo.
- **Not built (outside the brief):** nightly CSV export to a personal email, because it would send PHI outside the organisation.
- Stretch items: `/metrics`, a separate dead-letter store (rejects are only counted), and a full merge-audit endpoint.
- Kubernetes manifest.
- Login screen, passwords, token expiry and refresh (static demo tokens only).
- De-duplicating a shared phone **across** care managers: each manager calls a number once, but two managers may each call it.
- Fuzzy or phonetic name matching.

---

## Scaling to 5M records per tenant

Ingest moves behind a **queue** (for example, Kafka partitioned by tenant plus a blocking key such as last name and birth year). The API only validates, stores the raw payload and enqueues it, so bursts from ~120 feeds arriving at any time do not block callers.

**Backpressure:** consumers pull only as fast as the store can write. When consumer lag passes a threshold, the ingest API returns `429` with `Retry-After`. The demo never polls or retries; at this scale a scheduled puller would page through `/v1/members`, cap itself at 5 requests/second with a token bucket, and retry on `429` using `Retry-After` with exponential backoff. A retried page is harmless because ingest is idempotent.

**Duplicates and ordering:** delivery is at-least-once, so consumers stay idempotent. The `(tenant, member_key, content hash)` key turns redeliveries into no-ops. Ordering is not trusted: golden records are rebuilt from source rows by event time in UTC, so out-of-order messages converge to the same result. Partitioning by blocking key keeps all candidates for one person on one consumer, avoiding conflicting concurrent merges. Matching compares only records within a block, never all 5M.

**Store trade-offs:** the in-memory store gives up durability (data is lost on restart), horizontal scale (one instance, bounded by heap) and multi-instance consistency. At 5M records per tenant it would be replaced by a durable database with unique constraints and transactions, such as PostgreSQL partitioned by tenant. That gives up easy horizontal write scaling in exchange for the constraints that keep ingest idempotent and merges reversible. Read replicas are eventually consistent, so a just-saved outcome may briefly be missing from the worklist.

---

## AI usage

I used Microsoft Copilot to profile the sample data (hidden nickname duplicates, shared phones, timezone mix, consent counts), propose a design, and draft this README and the scaling note. I reviewed each proposal and made the decisions myself:
- Cut scope to the brief: in-memory store instead of PostgreSQL, no extra endpoints.
- Expose only consented, living members to agents; others stay in golden records but are hidden, for privacy.
- Treat the agent as acting for one care manager: access scoped by token, care manager field not exposed, static demo tokens.
- Worklist ordered gaps-first, then risk, then oldest contact, with one call per phone number per care manager; `GET` since no input is sent.

I also declined the stakeholder requests to call opted-out members and to email PHI exports. Generated code is checked by tests for replay, ordering, merge, undo, consent and scoping.

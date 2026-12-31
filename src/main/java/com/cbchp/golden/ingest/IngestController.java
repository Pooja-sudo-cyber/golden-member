package com.cbchp.golden.ingest;

import com.cbchp.golden.domain.IngestRun;
import com.cbchp.golden.security.CurrentCaller;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Push-based ingest. Admin token only. The service never polls sources and never retries outbound. */
@RestController
@RequestMapping(path = "/v1/ingest", consumes = MediaType.APPLICATION_JSON_VALUE)
public class IngestController {

    private final MemberIngestService memberIngest;
    private final ClaimIngestService claimIngest;

    public IngestController(MemberIngestService memberIngest, ClaimIngestService claimIngest) {
        this.memberIngest = memberIngest;
        this.claimIngest = claimIngest;
    }

    @PostMapping("/members")
    public IngestRun ingestMembers(@RequestBody JsonNode page) {
        return memberIngest.ingest(CurrentCaller.get().tenantId(), page);
    }

    @PostMapping("/claims")
    public IngestRun ingestClaims(@RequestBody JsonNode export) {
        return claimIngest.ingest(CurrentCaller.get().tenantId(), export);
    }
}

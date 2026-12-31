package com.cbchp.golden.query;

import com.cbchp.golden.security.CurrentCaller;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Read API for care managers' agents. Identifiers go in request bodies, never in URLs. */
@RestController
public class MemberController {

    private final MemberQueryService queries;
    private final WorklistService worklist;

    public MemberController(MemberQueryService queries, WorklistService worklist) {
        this.queries = queries;
        this.worklist = worklist;
    }

    @PostMapping("/v1/members/lookup")
    public MemberView lookup(@Valid @RequestBody LookupRequest request) {
        return queries.lookup(CurrentCaller.get(), request.memberKey());
    }

    @PostMapping("/v1/members/search")
    public List<MemberView> search(@RequestBody SearchRequest request) {
        return queries.search(CurrentCaller.get(), request);
    }

    @GetMapping("/v1/worklist")
    public List<WorklistEntry> worklist() {
        return worklist.worklist(CurrentCaller.get());
    }
}

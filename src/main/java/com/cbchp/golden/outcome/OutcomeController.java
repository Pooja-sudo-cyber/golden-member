package com.cbchp.golden.outcome;

import com.cbchp.golden.domain.Outcome;
import com.cbchp.golden.security.CurrentCaller;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OutcomeController {

    private final OutcomeService outcomeService;

    public OutcomeController(OutcomeService outcomeService) {
        this.outcomeService = outcomeService;
    }

    @PostMapping("/v1/members/{goldenId}/outcomes")
    @ResponseStatus(HttpStatus.CREATED)
    public Outcome record(@PathVariable String goldenId, @Valid @RequestBody OutcomeRequest request) {
        return outcomeService.record(CurrentCaller.get(), goldenId, request);
    }
}

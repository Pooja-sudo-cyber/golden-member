package com.cbchp.golden.security;

import com.cbchp.golden.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Resolves bearer tokens to callers. Token values are never logged. */
@Component
public class TokenRegistry {

    private static final Logger log = LoggerFactory.getLogger(TokenRegistry.class);

    private final List<AppProperties.TokenConfig> tokens;

    public TokenRegistry(AppProperties properties) {
        this.tokens = properties.tokens();
        validate();
    }

    public Optional<CallerContext> resolve(String presented) {
        if (presented == null || presented.isBlank()) {
            return Optional.empty();
        }
        byte[] presentedBytes = presented.getBytes(StandardCharsets.UTF_8);
        CallerContext match = null;
        // Check every token with a constant-time comparison so timing does not leak which token is close.
        for (AppProperties.TokenConfig config : tokens) {
            if (MessageDigest.isEqual(presentedBytes, config.token().getBytes(StandardCharsets.UTF_8))) {
                match = new CallerContext(config.tenant(), config.role(), config.careManager());
            }
        }
        return Optional.ofNullable(match);
    }

    private void validate() {
        Set<String> seen = new HashSet<>();
        for (AppProperties.TokenConfig config : tokens) {
            if (config.token() == null || config.token().isBlank() || config.tenant() == null || config.role() == null) {
                throw new IllegalStateException("Each configured token needs token, tenant and role");
            }
            if (!seen.add(config.token())) {
                throw new IllegalStateException("Configured tokens must be unique");
            }
            if (config.role() == Role.CARE_MANAGER && (config.careManager() == null || config.careManager().isBlank())) {
                throw new IllegalStateException("Care manager tokens need a care-manager value");
            }
        }
        if (tokens.stream().anyMatch(t -> t.token().startsWith("dev-"))) {
            log.warn("Development tokens are active; set token environment variables before deploying");
        }
        log.info("Loaded {} API tokens", tokens.size());
    }
}

package com.cbchp.golden.config;

import com.cbchp.golden.security.Role;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** Externalised configuration bound from {@code app.*}. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(List<TokenConfig> tokens) {

    public AppProperties {
        tokens = tokens == null ? List.of() : List.copyOf(tokens);
    }

    /** One static bearer token and the identity it grants. */
    public record TokenConfig(String token, String tenant, Role role, String careManager) {
    }
}

package com.cbchp.golden.query;

import jakarta.validation.constraints.NotBlank;

/** Member key travels in the body, never in the URL. */
public record LookupRequest(@NotBlank String memberKey) {
}

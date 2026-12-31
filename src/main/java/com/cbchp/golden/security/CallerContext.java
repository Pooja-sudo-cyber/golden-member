package com.cbchp.golden.security;

/**
 * Identity resolved from a bearer token. The tenant always comes from here, never from the request.
 *
 * @param careManager the care manager an agent acts for; {@code null} for admin callers
 */
public record CallerContext(String tenantId, Role role, String careManager) {
}

package com.cbchp.golden.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.InetAddress;
import java.util.List;

/**
 * Provides fixed local-demo identities; never register this filter outside the
 * demo profile.
 */
public class DemoAuthenticationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // if (!InetAddress.getByName(request.getRemoteAddr()).isLoopbackAddress()) {
        // response.sendError(HttpServletResponse.SC_FORBIDDEN);
        // return;
        // }
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.startsWith("/swagger-ui/") || path.startsWith("/v3/api-docs")) {
            chain.doFilter(request, response);
            return;
        }
        boolean careManagerRoute = path.equals("/v1/worklist") || path.startsWith("/v1/members/");
        Role role = careManagerRoute ? Role.CARE_MANAGER : Role.ADMIN;
        CallerContext caller = new CallerContext("cbchp", role,
                careManagerRoute ? "Alvarez R." : null);
        var authority = new SimpleGrantedAuthority("ROLE_" + role.name());
        var authentication = new UsernamePasswordAuthenticationToken(caller, null, List.of(authority));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        chain.doFilter(request, response);
    }
}

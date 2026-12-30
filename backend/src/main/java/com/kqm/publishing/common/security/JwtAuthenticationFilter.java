package com.kqm.publishing.common.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;

    private final com.kqm.publishing.infrastructure.persistence.mongo.repository.UserMongoRepository users;

    public JwtAuthenticationFilter(JwtService jwtService,
            com.kqm.publishing.infrastructure.persistence.mongo.repository.UserMongoRepository users) {
        this.users = users;
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                Claims claims = jwtService.parseAndVerify(token);
                String realm = claims.get("realm", String.class);
                if ("CUSTOMER".equals(realm) && !users.findById(claims.getSubject())
                        .map(u -> "ACTIVE".equals(u.getStatus())).orElse(false)) {
                    response.sendError(401);
                    return;
                }
                if ("CUSTOMER".equals(realm) || "ADMIN".equals(realm)) {
                    @SuppressWarnings("unchecked")
                    List<String> authorities = claims.get("authorities", List.class);
                    List<String> safeAuthorities = authorities == null ? List.of() : authorities;
                    var principal = new AuthenticatedPrincipal(
                        claims.getSubject(),
                        claims.get("email", String.class),
                        realm,
                        claims.get("deviceId", String.class),
                        safeAuthorities
                    );
                    var auth = new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        safeAuthorities.stream().map(SimpleGrantedAuthority::new).toList()
                    );
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            } catch (Exception ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }
}

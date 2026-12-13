package com.soa.workflow.config;

import com.soa.workflow.client.AuthServiceClient;
import com.soa.workflow.dto.AuthResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

/**
 * Stateless JWT filter that delegates token verification to Auth Service (Lab 2).
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final AuthServiceClient authServiceClient;

    public JwtAuthenticationFilter(AuthServiceClient authServiceClient) {
        this.authServiceClient = authServiceClient;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.equals("/")
                || path.equals("/index.html")
                || path.equals("/favicon.ico")
                || path.startsWith("/css/")
                || path.startsWith("/js/")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs")
                || path.equals("/api/workflow/auth/login")
                || path.equals("/api/workflow/health");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");

        try {
            if (authHeader != null && !authHeader.trim().isEmpty()) {
                SecurityTokenContext.setToken(authHeader);

                AuthResponse authResponse = authServiceClient.validateToken(authHeader);

                if (authResponse.isSuccess() && SecurityContextHolder.getContext().getAuthentication() == null) {
                    String username = authResponse.getUserName() != null
                            ? authResponse.getUserName()
                            : "authenticatedUser";

                    UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                            username,
                            null,
                            Collections.emptyList());
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                } else {
                    request.setAttribute("authErrorMessage", authResponse.getMessage());
                }
            } else {
                request.setAttribute("authErrorMessage",
                        "Vui lòng cung cấp JWT Token trong Header 'Authorization: Bearer <token>'");
            }

            filterChain.doFilter(request, response);
        } finally {
            SecurityTokenContext.clear();
        }
    }
}

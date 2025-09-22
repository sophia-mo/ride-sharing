package gofback.security;

import gofback.datasource.UserDataMapper;
import gofback.domain.User;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * JWT Authentication Filter to validate JWT tokens and set Spring Security context
 * This filter is stateless and validates JWT tokens for each request.
 */
@Component
public class JwtAuthenticationFilter implements Filter {

    private UserDataMapper userDataMapper;

    public JwtAuthenticationFilter() {
        this.userDataMapper = new UserDataMapper();
    }

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // No initialization needed for stateless JWT filter
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String requestURI = httpRequest.getRequestURI();

        // Skip JWT validation for public endpoints
        if (isPublicEndpoint(requestURI)) {
            chain.doFilter(request, response);
            return;
        }

        try {
            // Extract JWT token from request
            String token = JwtUtil.extractTokenFromRequest(httpRequest);

            if (token != null && JwtUtil.validateToken(token)) {
                // Extract user info from token
                String email = JwtUtil.extractEmail(token);
                String role = JwtUtil.extractRole(token);

                // Load user details for additional validation if needed
                User user = userDataMapper.findByEmail(email);
                if (user != null) {
                    // Create Spring Security authentication
                    List<SimpleGrantedAuthority> authorities = Arrays.asList(
                        new SimpleGrantedAuthority("ROLE_" + role.toUpperCase())
                    );

                    UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(email, null, authorities);

                    // Set authentication in security context
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } else {
                // Invalid or missing token
                sendUnauthorizedResponse(httpResponse);
                return;
            }

        } catch (Exception e) {
            // Token validation failed
            sendUnauthorizedResponse(httpResponse);
            return;
        }

        // Continue with the filter chain
        chain.doFilter(request, response);
    }

    /**
     * Check if the endpoint is public and doesn't require authentication
     */
    private boolean isPublicEndpoint(String requestURI) {
        return requestURI.equals("/") ||
               requestURI.startsWith("/api/auth/") ||
               requestURI.startsWith("/css/") ||
               requestURI.startsWith("/js/") ||
               requestURI.startsWith("/images/") ||
               requestURI.startsWith("/error/") ||
               requestURI.endsWith(".html") ||
               requestURI.endsWith(".css") ||
               requestURI.endsWith(".js") ||
               requestURI.endsWith(".png") ||
               requestURI.endsWith(".jpg") ||
               requestURI.endsWith(".ico");
    }

    /**
     * Send unauthorized response
     */
    private void sendUnauthorizedResponse(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"Unauthorized\",\"message\":\"Valid JWT token required\"}");
    }

    @Override
    public void destroy() {
        // Cleanup resources if needed
    }
}
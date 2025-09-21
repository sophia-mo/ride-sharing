package gofback.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT utility class for token generation, validation, and parsing
 */
public class JwtUtil {

    // 24 hours in milliseconds
    private static final long JWT_EXPIRATION = 24 * 60 * 60 * 1000;

    // Secret key for signing JWTs - in production, this should be from environment variables
    private static final String JWT_SECRET = System.getenv("JWT_SECRET") != null ?
        System.getenv("JWT_SECRET") : "gof-ride-share-jwt-secret-key-that-is-long-enough-for-hs256-algorithm";

    private static final SecretKey secretKey = Keys.hmacShaKeyFor(JWT_SECRET.getBytes());

    /**
     * Generate JWT token for authenticated user
     */
    public static String generateToken(String userId, String email, String role) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("email", email);
        claims.put("role", role);

        return createToken(claims, email);
    }

    /**
     * Create JWT token with claims and subject
     */
    private static String createToken(Map<String, Object> claims, String subject) {
        Date now = new Date();
        Date expirationDate = new Date(now.getTime() + JWT_EXPIRATION);

        return Jwts.builder()
                .claims(claims)
                .subject(subject)
                .issuedAt(now)
                .expiration(expirationDate)
                .signWith(secretKey)
                .compact();
    }

    /**
     * Extract email (subject) from JWT token
     */
    public static String extractEmail(String token) {
        return extractClaims(token).getSubject();
    }

    /**
     * Extract user ID from JWT token
     */
    public static String extractUserId(String token) {
        return extractClaims(token).get("userId", String.class);
    }

    /**
     * Extract user role from JWT token
     */
    public static String extractRole(String token) {
        return extractClaims(token).get("role", String.class);
    }

    /**
     * Extract expiration date from JWT token
     */
    public static Date extractExpiration(String token) {
        return extractClaims(token).getExpiration();
    }

    /**
     * Extract all claims from JWT token
     */
    private static Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Check if JWT token is expired
     */
    public static boolean isTokenExpired(String token) {
        try {
            Date expiration = extractExpiration(token);
            return expiration.before(new Date());
        } catch (Exception e) {
            return true;
        }
    }

    /**
     * Validate JWT token
     */
    public static boolean validateToken(String token, String email) {
        try {
            String extractedEmail = extractEmail(token);
            return (extractedEmail.equals(email) && !isTokenExpired(token));
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Validate JWT token without email check
     */
    public static boolean validateToken(String token) {
        try {
            extractClaims(token);
            return !isTokenExpired(token);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Extract JWT token from Authorization header
     */
    public static String extractTokenFromRequest(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }

    /**
     * Get remaining time until token expires (in minutes)
     */
    public static long getTokenExpirationMinutes(String token) {
        try {
            Date expiration = extractExpiration(token);
            long timeUntilExpiration = expiration.getTime() - new Date().getTime();
            return Math.max(0, timeUntilExpiration / (60 * 1000));
        } catch (Exception e) {
            return 0;
        }
    }
}
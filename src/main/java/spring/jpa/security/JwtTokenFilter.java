package spring.jpa.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class JwtTokenFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    public JwtTokenFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        // Debug logging
        System.out.println("=== JWT FILTER DEBUG ===");
        System.out.println("Path: " + request.getRequestURI());
        System.out.println("Method: " + request.getMethod());

        String token = resolveToken(request);

        if (token != null) {
            System.out.println("Token found: " + token.substring(0, Math.min(20, token.length())) + "...");
            try {
                Authentication auth = jwtUtil.getAuthentication(token);
                SecurityContextHolder.getContext().setAuthentication(auth);
                System.out.println("Authentication set. Authorities: " + auth.getAuthorities());
                System.out.println("Principal: " + auth.getName());
            } catch (Exception e) {
                System.err.println("JWT validation failed: " + e.getMessage());
                e.printStackTrace();
            }
        } else {
            System.out.println("No token found in request");
        }

        filterChain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        // Method 1: Try to get from Authorization header (Bearer token)
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            System.out.println("Token found in Authorization header");
            return bearerToken.substring(7);
        }

        // Method 2: Try to get from Cookie header (as string)
        // This is what Thunder Client/Postman sends
        String cookieHeader = request.getHeader("Cookie");
        if (cookieHeader != null) {
            System.out.println("Cookie header: " + cookieHeader);
            // Parse the cookie string manually
            String[] cookies = cookieHeader.split(";");
            for (String cookie : cookies) {
                String trimmedCookie = cookie.trim();
                if (trimmedCookie.startsWith("JWT=")) {
                    String token = trimmedCookie.substring(4); // Remove "JWT="
                    System.out.println("Token found in Cookie header");
                    return token;
                }
            }
        }

        // Method 3: Try to get from actual Cookie objects (browser)
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if ("JWT".equals(cookie.getName())) {
                    System.out.println("Token found in Cookie object");
                    return cookie.getValue();
                }
            }
        }

        return null;
    }
}
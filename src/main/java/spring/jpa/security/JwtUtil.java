package spring.jpa.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class JwtUtil {

    private final Key secretKey;
    private final long validityInMilliseconds = 48 * 3600 * 1000; // 48 hours

    public JwtUtil(@Value("${jwt.secret}") String secret) {
        this.secretKey = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(secret)
        );
    }

    // ================= TOKEN GENERATION =================

    public String generateToken(String username, List<String> roles) {
        List<String> normalizedRoles = roles.stream()
                .map(r -> r == null ? "" : r)
                .map(r -> r.startsWith("ROLE_") ? r.substring("ROLE_".length()) : r)
                .map(String::toUpperCase)
                .filter(r -> !r.isBlank())
                .toList();
        return Jwts.builder()
                .setSubject(username)
                .claim("roles", String.join(",", normalizedRoles))
                .setIssuedAt(new Date())
                .setExpiration(
                        new Date(System.currentTimeMillis() + validityInMilliseconds)
                )
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();
    }

    // ================= TOKEN PARSING =================

    public Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    public List<String> extractRoles(String token) {
        String roles = extractAllClaims(token).get("roles", String.class);
        return List.of(roles.split(","));
    }

    // ================= SPRING SECURITY =================

    public Authentication getAuthentication(String token) {
        Claims claims = extractAllClaims(token);

        List<GrantedAuthority> authorities = extractRoles(token).stream()
                .map(role -> role.startsWith("ROLE_") ? role : "ROLE_" + role)
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());

        authorities.forEach(a -> System.out.println("Authority: " + a.getAuthority()));

        return new UsernamePasswordAuthenticationToken(
                claims.getSubject(),
                null,
                authorities
        );
    }

    // ================= VALIDATION =================

    public boolean isTokenExpired(String token) {
        return extractAllClaims(token)
                .getExpiration()
                .before(new Date());
    }

    public boolean validateToken(String token, String username) {
        return username.equals(extractUsername(token)) && !isTokenExpired(token);
    }
    
    // ================= NEW GETTER FOR EXPIRY =================

    /**
     * @return The token validity duration in milliseconds.
     */
    public long getValidityInMilliseconds() {
        return validityInMilliseconds;
    }
}

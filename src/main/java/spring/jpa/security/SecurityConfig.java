package spring.jpa.security;

import org.springframework.boot.autoconfigure.security.servlet.PathRequest;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private final JwtTokenFilter jwtTokenFilter;
    
    public SecurityConfig(JwtUtil jwtUtil) {
        this.jwtTokenFilter = new JwtTokenFilter(jwtUtil);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // ========== PUBLIC PATHS (NO AUTHENTICATION NEEDED) ==========
                // CRITICAL: Auth endpoints MUST be permitAll for login to work
                .requestMatchers("/auth/**").permitAll()
                .requestMatchers("/auth/login").permitAll()  // Explicit login path
                .requestMatchers("/auth/signup").permitAll() // Explicit signup path
                
                // Static resources
                .requestMatchers(PathRequest.toStaticResources().atCommonLocations()).permitAll()
                .requestMatchers("/index.html", "/signup.html", "/login.html").permitAll()
                .requestMatchers("/favicon.ico").permitAll()
                .requestMatchers("/js/**", "/css/**").permitAll()
                
                // ========== AUTHENTICATED PATHS ==========
                .requestMatchers("/welcome.html").authenticated()
                
                // ========== USER-SPECIFIC ENDPOINTS ==========
                // These allow users to access their own data
                .requestMatchers("/etudiant/me").hasAnyRole("ADMIN", "ETUDIANT")
                .requestMatchers("/formateur/me").hasAnyRole("ADMIN", "FORMATEUR")
                .requestMatchers("/etudiants/me").hasAnyRole("ADMIN", "ETUDIANT")
                .requestMatchers("/formateurs/me/**").hasAnyRole("ADMIN", "FORMATEUR")
                
                // ========== ADMIN REST ENDPOINTS (PLURAL) ==========
                // IMPORTANT: These MUST come before the broader /etudiant/** and /formateur/** patterns
                .requestMatchers("/etudiants/**").hasRole("ADMIN")
                .requestMatchers("/formateurs/**").hasRole("ADMIN")
                .requestMatchers("/cours/me").hasAnyRole("ADMIN", "FORMATEUR")
                .requestMatchers("/cours/**").hasRole("ADMIN")
                .requestMatchers("/notes/**").authenticated()
                .requestMatchers("/sessions/**").hasRole("ADMIN")
                .requestMatchers("/specialites/**").hasRole("ADMIN")
                .requestMatchers("/groupes/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/seances/**").permitAll()
                .requestMatchers("/seances/**").hasRole("ADMIN")
                .requestMatchers("/reports/**").authenticated()
                .requestMatchers("/inscriptions/by-course/**").hasAnyRole("ADMIN", "FORMATEUR")
                .requestMatchers("/inscriptions/**").hasAnyRole("ADMIN", "ETUDIANT")
                
                // ========== ADMIN MVC ENDPOINTS ==========
                .requestMatchers("/admin/**").hasRole("ADMIN")
                
                // ========== BROADER USER PATTERNS (MUST COME AFTER SPECIFIC ONES) ==========
                .requestMatchers("/etudiant/**").hasAnyRole("ADMIN", "ETUDIANT")
                .requestMatchers("/formateur/**").hasAnyRole("ADMIN", "FORMATEUR")
                
                // All other requests require authentication
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtTokenFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

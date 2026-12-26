package com.kqm.publishing.common.security;

import com.kqm.publishing.common.config.AppProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    private final JwtAuthenticationFilter jwtFilter;
    private final AppProperties properties;

    public SecurityConfig(JwtAuthenticationFilter jwtFilter, AppProperties properties) {
        this.jwtFilter = jwtFilter;
        this.properties = properties;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(ex -> ex.authenticationEntryPoint((req, res, authEx) -> {
                res.setStatus(401);
                res.setContentType("application/json");
                res.getWriter().write("{\"success\":false,\"data\":null,\"error\":{\"code\":\"UNAUTHORIZED\",\"message\":\"Session expired. Please sign in again.\"}}");
            }))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers("/api/v1/auth/**").permitAll()
                .requestMatchers("/api/v1/payments/razorpay/webhook").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/orders/quote", "/api/v1/orders/website-checkout", "/api/v1/payments/razorpay/verify-website").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/books/**", "/api/v1/categories/**", "/api/v1/authors/**", "/api/v1/cms/public/**", "/api/v1/reviews/book/**", "/api/v1/reviews/recent-verified").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/newsletter/subscribe", "/api/v1/support/contact").permitAll()
                .requestMatchers("/api/v1/admin/**").hasAnyRole(
                    "SUPER_ADMIN", "ADMINISTRATOR", "BOOK_MANAGER", "CONTENT_MANAGER",
                    "ORDER_MANAGER", "CUSTOMER_SUPPORT", "FINANCE_MANAGER", "READ_ONLY_ANALYST"
                )
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
            .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        Set<String> origins = new LinkedHashSet<>();
        if (properties.cors().allowedOrigins() != null) {
            origins.addAll(properties.cors().allowedOrigins());
        }
        origins.addAll(List.of(
            "https://pathologyprasuna.com",
            "https://www.pathologyprasuna.com",
            "https://admin.pathologyprasuna.com",
            "https://pathologyprasunna.com",
            "https://www.pathologyprasunna.com",
            "https://admin.pathologyprasunna.com",
            "https://*.vercel.app",
            "http://localhost:3000",
            "http://localhost:3001"
        ));
        config.setAllowedOriginPatterns(new ArrayList<>(origins));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key", "X-Device-Installation-Id"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}

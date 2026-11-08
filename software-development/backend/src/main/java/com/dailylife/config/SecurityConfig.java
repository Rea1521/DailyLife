package com.dailylife.config;

import com.dailylife.auth.JwtAuthenticationFilter;
import com.dailylife.auth.JwtService;
import com.dailylife.common.error.ApiError;
import com.dailylife.common.web.RequestIdFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

    private static final List<String> ALLOWED_HEADERS =
            List.of("Authorization", "Content-Type", "X-CSRF", "X-Client", "If-Match", "X-Request-Id");

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwt, ObjectMapper mapper) throws Exception {
        http
                // Bearer-token API; the two cookie endpoints have their own CSRF check (DEC-03).
                .csrf(csrf -> csrf.disable())
                .cors(cors -> { })
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(f -> f.disable())
                .httpBasic(b -> b.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e.authenticationEntryPoint((req, res, ex) -> {
                    res.setStatus(401);
                    res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    mapper.writeValue(res.getOutputStream(), new ApiError(Instant.now(), 401, "UNAUTHORIZED",
                            "Authentication required.", null, req.getRequestURI(), MDC.get(RequestIdFilter.MDC_KEY)));
                }))
                .addFilterBefore(new JwtAuthenticationFilter(jwt), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(AppProperties props) {
        List<String> origins = props.cors().allowedOrigins();

        CorsConfiguration auth = new CorsConfiguration();
        auth.setAllowedOrigins(origins);
        auth.setAllowedMethods(List.of("POST", "OPTIONS"));
        auth.setAllowedHeaders(ALLOWED_HEADERS);
        auth.setExposedHeaders(List.of("X-Request-Id"));
        auth.setAllowCredentials(true);
        auth.setMaxAge(3600L);

        CorsConfiguration api = new CorsConfiguration();
        api.setAllowedOrigins(origins);
        api.setAllowedMethods(List.of("GET", "POST", "PATCH", "PUT", "DELETE", "OPTIONS"));
        api.setAllowedHeaders(ALLOWED_HEADERS);
        api.setExposedHeaders(List.of("ETag", "Location", "X-Request-Id"));
        api.setAllowCredentials(false);
        api.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/v1/auth/**", auth);
        source.registerCorsConfiguration("/**", api);
        return source;
    }

    @Bean
    PasswordEncoder passwordEncoder(AppProperties props) {
        return new BCryptPasswordEncoder(props.security().bcryptStrength());
    }
}

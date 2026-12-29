package com.gigged.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gigged.common.api.ApiErrorResponse;
import com.gigged.identity.auth.JwtAuthenticationFilter;
import com.gigged.identity.repository.UserRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtFilter,
                        ObjectMapper objectMapper,
                        @Value("${spring.h2.console.enabled:false}") boolean h2ConsoleEnabled
    ) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> {})
                                .headers(headers -> headers.frameOptions(frameOptions -> frameOptions.sameOrigin()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> {
                            boolean loginRequest = HttpMethod.POST.matches(request.getMethod())
                                    && "/api/auth/login".equals(request.getServletPath());
                            writeError(
                                    response,
                                    objectMapper,
                                    HttpServletResponse.SC_UNAUTHORIZED,
                                    loginRequest ? "INVALID_CREDENTIALS" : "UNAUTHORIZED",
                                    loginRequest ? "Email or password is incorrect." : "Authentication required."
                            );
                        })
                        .accessDeniedHandler((request, response, exception) -> writeError(
                                response,
                                objectMapper,
                                HttpServletResponse.SC_FORBIDDEN,
                                "FORBIDDEN",
                                "You do not have permission to access this resource."
                        )))
                                .authorizeHttpRequests(authorize -> {
                                        if (h2ConsoleEnabled) {
                                                authorize.requestMatchers("/h2-console", "/h2-console/**").permitAll();
                                        }
                                        authorize
                                                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                                                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login", "/api/auth/otp/login", "/api/auth/otp/verify").permitAll()
                                                        .requestMatchers(HttpMethod.GET, "/media/**").permitAll()
                                                        .requestMatchers(HttpMethod.GET, "/", "/index.html", "/assets/**", "/favicon.ico").permitAll()
                                                        .requestMatchers("/actuator/health", "/actuator/info", "/api/docs/**", "/api/docs/ui/**").permitAll()
                                                        .requestMatchers("/api/artists/me/**", "/api/admin/**").authenticated()
                                                        .requestMatchers(HttpMethod.GET, "/api/artists", "/api/artists/**").permitAll()
                                                        .requestMatchers(HttpMethod.GET, "/api/gigs", "/api/gigs/**").permitAll()
                                                        .anyRequest().authenticated();
                                })
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    UserDetailsService userDetailsService(UserRepository userRepository) {
        return email -> userRepository.findByEmail(email.toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new UsernameNotFoundException("Account not found."));
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(GiggedProperties properties) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.stream(properties.cors().allowedOrigin().split(","))
                .map(String::trim)
                .filter(origin -> !origin.isBlank())
                .toList());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private void writeError(
            HttpServletResponse response,
            ObjectMapper objectMapper,
            int status,
            String code,
            String message
    ) throws java.io.IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        objectMapper.writeValue(response.getOutputStream(), new ApiErrorResponse(status, code, message, Map.of()));
    }
}
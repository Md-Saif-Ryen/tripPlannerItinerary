package com.example.tripItinerary.security.config;

import com.example.tripItinerary.security.jwt.JwtAuthenticationEntryPoint;
import com.example.tripItinerary.security.jwt.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;

import org.springframework.security.config.Customizer;

import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;

import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.core.userdetails.UserDetailsService;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;

import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

        private final JwtAuthenticationFilter jwtAuthenticationFilter;

        private final JwtAuthenticationEntryPoint authenticationEntryPoint;

        private final UserDetailsService userDetailsService;

        @Bean
        PasswordEncoder passwordEncoder() {

                return new BCryptPasswordEncoder();

        }

        @Bean
        CorsConfigurationSource corsConfigurationSource() {

                CorsConfiguration configuration = new CorsConfiguration();

                configuration.setAllowedOrigins(List.of(
                                "http://localhost:3000",
                                "https://admin.travilo.qodenexus.com",
                                "https://travilo.qodenexus.com"));

                configuration.setAllowedMethods(List.of(
                                "GET",
                                "POST",
                                "PUT",
                                "PATCH",
                                "DELETE",
                                "OPTIONS"));

                configuration.setAllowedHeaders(List.of(
                                "Authorization",
                                "Content-Type",
                                "Accept",
                                "Origin",
                                "X-Requested-With"));

                configuration.setExposedHeaders(List.of(
                                "Authorization"));

                configuration.setAllowCredentials(true);

                configuration.setMaxAge(3600L);

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();

                source.registerCorsConfiguration("/**", configuration);

                return source;
        }

        @SuppressWarnings("deprecation")
        @Bean
        AuthenticationProvider authenticationProvider() {

                DaoAuthenticationProvider provider = new DaoAuthenticationProvider();

                provider.setUserDetailsService(userDetailsService);

                provider.setPasswordEncoder(passwordEncoder());

                return provider;

        }

        @Bean
        AuthenticationManager authenticationManager(
                        AuthenticationConfiguration configuration) throws Exception {

                return configuration.getAuthenticationManager();

        }

        @Bean
        SecurityFilterChain securityFilterChain(HttpSecurity http)
                        throws Exception {

                http

                                .csrf(csrf -> csrf.disable())

                                .cors(Customizer.withDefaults())

                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                                .exceptionHandling(exception -> exception
                                                .authenticationEntryPoint(authenticationEntryPoint))

                                .authenticationProvider(authenticationProvider())

                                .authorizeHttpRequests(auth -> auth

                                                // Swagger
                                                .requestMatchers(
                                                                "/swagger-ui/**",
                                                                "/v3/api-docs/**",
                                                                "/swagger-ui.html")
                                                .permitAll()

                                                // Authentication
                                                .requestMatchers("/api/v1/auth/**",
                                                                "/api/v1/users/**",
                                                                "/api/v1/hotels/**",
                                                                "/api/v1/restaurants/**",
                                                                "/api/itineraries/**",
                                                                "/api/v1/locations/**",
                                                                "/api/v1/hotel-images/**",
                                                                "/api/v1/hotel-reviews/**",
                                                                "/api/v1/restaurant-images/**",
                                                                "/api/v1/restaurant-reviews/**",
                                                                "/api/v1/tourist-place-images/**",
                                                                "/api/v1/tourist-place-reviews/**",
                                                                "/api/v1/amenities/**",
                                                                "/api/v1/tourist-places/**",
                                                                "/api/notifications/**",
                                                                "/actuator/**",
                                                                "/api/v1/tourist-places/**")
                                                .permitAll()

                                                // Public APIs
                                                .requestMatchers(HttpMethod.GET,
                                                                "/api/v1/location/**",
                                                                "/api/v1/tourist-place/**",
                                                                "/api/v1/restaurant/**",
                                                                "/api/v1/hotel/**")
                                                .permitAll()

                                                // Admin APIs
                                                .requestMatchers("/api/v1/admin/**")
                                                .hasRole("ADMIN")

                                                // Everything else
                                                .anyRequest()
                                                .authenticated()

                                )

                                .addFilterBefore(
                                                jwtAuthenticationFilter,
                                                UsernamePasswordAuthenticationFilter.class);

                return http.build();

        }

}
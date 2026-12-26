package com.tokorumahan.api.auth.infrastructure;

import com.tokorumahan.api.auth.application.AuthService;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Konfigurasi keamanan HTTP default-deny (CON-10).
 * Hanya membuka endpoint publik bootstrap USR satu kali, login AUTH, dan health check;
 * seluruh endpoint lain mensyaratkan Bearer token sesi aktif di server.
 */
@Configuration
public class SecurityConfiguration {

    private static final String UNAUTHENTICATED_BODY =
            "{\"error\":{\"code\":\"UNAUTHENTICATED\",\"message\":\"Silakan masuk dengan PIN Anda.\"}}";

    private static final String FORBIDDEN_BODY =
            "{\"error\":{\"code\":\"FORBIDDEN\",\"message\":\"Fitur ini hanya untuk Pemilik.\"}}";

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ObjectProvider<AuthService> authServiceProvider) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/users/bootstrap/status").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/users/bootstrap").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/health", "/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/business-units/**").hasRole("OWNER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/categories").hasRole("OWNER")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/categories/**").hasRole("OWNER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/products").hasRole("OWNER")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/products/**").hasRole("OWNER")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/products/*/units").hasRole("OWNER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/products/*/price-history").hasRole("OWNER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/products/*/batches").hasRole("OWNER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/products/*/purchase-history").hasRole("OWNER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/inventory/low-stock").hasRole("OWNER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/inventory/movements").hasRole("OWNER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/stock-adjustments").hasRole("OWNER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/stock-adjustments").hasRole("OWNER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/shopping-list").hasRole("OWNER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/shopping-list").hasRole("OWNER")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/shopping-list/**").hasRole("OWNER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/stock-review-flags").hasRole("OWNER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/stock-review-flags/**").hasRole("OWNER")
                        .requestMatchers("/api/v1/stock-purchases", "/api/v1/stock-purchases/**").hasRole("OWNER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/sales/*/cancel").hasRole("OWNER")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/customers/**").hasRole("OWNER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/cash/balances", "/api/v1/cash/transactions").hasRole("OWNER")
                        .requestMatchers("/api/v1/owner-withdrawals", "/api/v1/owner-withdrawals/**").hasRole("OWNER")
                        .requestMatchers("/api/v1/cash-transfers", "/api/v1/cash-transfers/**").hasRole("OWNER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/daily-operations/open").hasRole("OWNER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/daily-operations/non-operational").hasRole("OWNER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/daily-operations/*/closing-summary").hasRole("OWNER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/daily-operations/*/close").hasRole("OWNER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/daily-operations/*/corrections").hasRole("OWNER")
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpStatus.UNAUTHORIZED.value());
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write(UNAUTHENTICATED_BODY);
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpStatus.FORBIDDEN.value());
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write(FORBIDDEN_BODY);
                        }));

        AuthService authService = authServiceProvider.getIfAvailable();
        if (authService != null) {
            http.addFilterBefore(
                    new BearerSessionAuthenticationFilter(authService),
                    UsernamePasswordAuthenticationFilter.class);
        }

        return http.build();
    }
}

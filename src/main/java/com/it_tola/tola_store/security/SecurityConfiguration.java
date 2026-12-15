package com.it_tola.tola_store.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.it_tola.tola_store.data.SingleResponse;
import com.it_tola.tola_store.security.csrf.CsrfCookieFilter;
import com.it_tola.tola_store.security.csrf.SpaCsrfTokenRequestHandler;
import com.it_tola.tola_store.security.handler.CustomAccessDeniedHandler;
import com.it_tola.tola_store.security.handler.CustomAuthenticationEntryPoint;
import com.it_tola.tola_store.security.jwt.JwtAuthenticationFilter;
import com.it_tola.tola_store.security.session.AdminRedisSessionFilter;
import com.it_tola.tola_store.security.session.RedisAdminSessionService;
import com.it_tola.tola_store.security.turnstile.TurnstileFilter;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.web.cors.CorsConfigurationSource;

import java.nio.charset.StandardCharsets;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfiguration {

    private final CorsConfigurationSource corsConfigurationSource;
    private final UserDetailsService userDetailsService;
    private final CustomAuthenticationEntryPoint customAuthenticationEntryPoint;
    private final CustomAccessDeniedHandler customAccessDeniedHandler;
    private final ObjectMapper objectMapper;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final AdminRedisSessionFilter adminRedisSessionFilter;
    private final RedisAdminSessionService redisAdminSessionService;
    private final TurnstileFilter turnstileFilter;

    @Value("${server.servlet.session.cookie.secure:false}")
    private boolean sessionCookieSecure;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public CookieCsrfTokenRepository csrfTokenRepository() {
        CookieCsrfTokenRepository tokenRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        tokenRepository.setCookiePath("/");
        tokenRepository.setCookieCustomizer(cookie -> {
            cookie.sameSite("Lax");
            cookie.path("/");
            if (sessionCookieSecure) {
                cookie.secure(true);
            }
        });
        return tokenRepository;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository())
                        .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler())
                        .ignoringRequestMatchers(
                                "/auth/login",
                                "/auth/register",
                                "/auth/me",
                                "/auth/otp/**",
                                "/auth/mfa/**",
                                "/auth/refresh",
                                "/auth/google",
                                "/auth/csrf",
                                "/security/public-key",
                                "/payments/payway/**",
                                "/ws/**",
                                "/call",
                                "/call/**",
                                "/api/v1/call",
                                "/api/v1/call/**",
                                "/actuator/health",
                                "/actuator/health/**"
                        )
                )
                .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
                .addFilterBefore(turnstileFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(adminRedisSessionFilter, CsrfCookieFilter.class)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .securityContext(context -> context.securityContextRepository(securityContextRepository()))
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .sessionFixation(fixation -> fixation.changeSessionId())
                )
                .logout(logout -> logout
                        .logoutUrl("/auth/logout")
                        .logoutSuccessHandler((request, response, authentication) -> {
                            HttpSession session = request.getSession(false);
                            if (session != null) {
                                redisAdminSessionService.invalidate(session.getId());
                            }
                            redisAdminSessionService.attachClearAdminSessionCookie(response);
                            response.setStatus(HttpServletResponse.SC_OK);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            SingleResponse<Void> body = SingleResponse.success("Logged out successfully", null);
                            objectMapper.writeValue(response.getWriter(), body);
                        })
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                )
                .authorizeHttpRequests(auth -> auth
                        // Public auth endpoints
                        .requestMatchers(
                                "/auth/login",
                                "/auth/register",
                                "/auth/me",
                                "/auth/otp/**",
                                "/auth/mfa/**",
                                "/auth/refresh",
                                "/auth/google",
                                "/auth/csrf",
                                "/security/public-key"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET,
                                        "/product",       
                                        "/product/*",
                                        "/category",
                                        "/category/*",
                                        "/category/getAll"
                                ).permitAll()
                        .requestMatchers(
                                "/product/getAll",
                                "/category/getAll",
                                "/ws/**",
                                "/call",
                                "/call/**",
                                "/api/v1/call",
                                "/api/v1/call/**",
                                "/reports/best-selling-products",
                                "/reports/best-selling-product",
                                "/best-selling-products",
                                "/best-selling-product",
                                "/payments/payway/callback",
                                "/payments/payway/check-payment/**",
                                "/payments/payway/check-payment-by-order/**",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/actuator/health",
                                "/actuator/health/**"
                        ).permitAll()
                        // Admin-only endpoints
                        .requestMatchers(
                                "/auth/viewAll",
                                "/reports/category-percentage",
                                "/reports/category-percentage/**",
                                "/category-percentage",
                                "/category-percentage/**",
                                "/delivery-settings/**",
                                "/suppliers/**"
                        ).hasRole("ADMIN")
                        // Default: protect all other authenticated endpoints
                        .anyRequest().authenticated()
                )
                .authenticationProvider(authenticationProviderBean())
                .exceptionHandling(ex -> {
                    ex.authenticationEntryPoint(customAuthenticationEntryPoint);
                    ex.accessDeniedHandler(customAccessDeniedHandler);
                })
                .build();
    }

    @Bean
    public AuthenticationManager authenticationManagerBean(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    @Bean
    public AuthenticationProvider authenticationProviderBean() {
        DaoAuthenticationProvider authenticationProvider = new DaoAuthenticationProvider(userDetailsService);
        authenticationProvider.setPasswordEncoder(passwordEncoder());
        return authenticationProvider;
    }
}

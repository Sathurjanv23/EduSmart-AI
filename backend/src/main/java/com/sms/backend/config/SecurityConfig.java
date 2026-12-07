package com.sms.backend.config;

import java.io.IOException;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sms.backend.exception.ApiErrorResponse;
import com.sms.backend.security.CookieService;
import com.sms.backend.security.CorrelationIdFilter;
import com.sms.backend.security.CsrfCookieFilter;
import com.sms.backend.security.RequestOriginValidationFilter;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    private final JwtFilter jwtFilter;
    private final ObjectMapper objectMapper;
    private final CookieService cookieService;
    private final RequestOriginValidationFilter requestOriginValidationFilter;

    public SecurityConfig(
            JwtFilter jwtFilter,
            ObjectMapper objectMapper,
            CookieService cookieService,
            RequestOriginValidationFilter requestOriginValidationFilter) {
        this.jwtFilter = jwtFilter;
        this.objectMapper = objectMapper;
        this.cookieService = cookieService;
        this.requestOriginValidationFilter = requestOriginValidationFilter;
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public FilterRegistrationBean<JwtFilter> disableContainerJwtFilterRegistration(JwtFilter filter) {
        FilterRegistrationBean<JwtFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<RequestOriginValidationFilter> disableContainerOriginFilterRegistration(
            RequestOriginValidationFilter filter) {
        FilterRegistrationBean<RequestOriginValidationFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        CookieCsrfTokenRepository tokenRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        tokenRepository.setHeaderName("X-XSRF-TOKEN");
        tokenRepository.setCookiePath("/");
        tokenRepository.setCookieCustomizer(cookie -> {
            cookie.sameSite(cookieService.getSameSite());
            cookie.secure(cookieService.isCookieSecure());
            if (cookieService.getDomain() != null) {
                cookie.domain(cookieService.getDomain());
            }
        });

        CsrfTokenRequestAttributeHandler requestHandler = new CsrfTokenRequestAttributeHandler();
        requestHandler.setCsrfRequestAttributeName(null);

        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf
                .csrfTokenRepository(tokenRepository)
                .csrfTokenRequestHandler(requestHandler)
                .ignoringRequestMatchers(
                    "/api/auth/login", "/api/auth/signup", "/api/auth/register",
                    "/api/auth/verify-otp", "/api/auth/resend-otp",
                    "/api/auth/forgot-password", "/api/auth/reset-password",
                    "/actuator/**"
                ))
            .httpBasic(httpBasic -> httpBasic.disable())
            .formLogin(form -> form.disable())
            .logout(logout -> logout.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, exception) -> writeSecurityError(
                    response, 401, "UNAUTHORIZED", "Authentication is required", request.getRequestURI()))
                .accessDeniedHandler((request, response, exception) -> writeSecurityError(
                    response, 403, "FORBIDDEN", "You are not allowed to access this resource", request.getRequestURI())))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(
                    "/api/auth/login", "/api/auth/signup", "/api/auth/register",
                    "/api/auth/verify-otp", "/api/auth/resend-otp",
                    "/api/auth/forgot-password", "/api/auth/reset-password",
                    "/api/auth/csrf").permitAll()
                .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info", "/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                .requestMatchers("/api/auth/me", "/api/auth/logout").authenticated()

                .requestMatchers("/api/admin/**").hasAuthority("ADMIN")
                .requestMatchers("/api/teacher/**").hasAnyAuthority("TEACHER", "ADMIN")
                .requestMatchers("/api/student/**").hasAnyAuthority("STUDENT", "ADMIN")
                .requestMatchers("/api/parent/**", "/api/parents/**").hasAnyAuthority("PARENT", "ADMIN")
                .requestMatchers("/api/ml/**").hasAnyAuthority("ADMIN", "TEACHER")

                .requestMatchers(HttpMethod.POST, "/api/students/**").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/students/**").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/students/**").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/students", "/api/students/page").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/students/me").hasAnyAuthority("ADMIN", "STUDENT")
                .requestMatchers(HttpMethod.GET, "/api/students/parent").hasAnyAuthority("ADMIN", "PARENT")
                .requestMatchers(HttpMethod.GET, "/api/students/class/**").hasAnyAuthority("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.GET, "/api/students/*").hasAnyAuthority("ADMIN", "TEACHER", "STUDENT", "PARENT")
                .requestMatchers("/api/students/**").hasAuthority("ADMIN")

                .requestMatchers(HttpMethod.POST, "/api/attendance/**", "/api/marks/**").hasAnyAuthority("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.PUT, "/api/attendance/**", "/api/marks/**").hasAnyAuthority("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.GET, "/api/attendance", "/api/marks").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/attendance/me", "/api/marks/me").hasAnyAuthority("ADMIN", "STUDENT")
                .requestMatchers(HttpMethod.GET, "/api/attendance/student/*", "/api/marks/student/*").hasAnyAuthority("ADMIN", "TEACHER", "STUDENT", "PARENT")
                .requestMatchers(HttpMethod.GET, "/api/attendance/**", "/api/marks/**").hasAnyAuthority("ADMIN", "TEACHER")

                .requestMatchers(HttpMethod.POST, "/api/assignments/submissions").hasAuthority("STUDENT")
                .requestMatchers(HttpMethod.PATCH, "/api/assignments/submissions/*/grade").hasAnyAuthority("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.PATCH, "/api/assignments/submissions/*/review").hasAnyAuthority("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/assignments/submissions/publish").hasAnyAuthority("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.GET, "/api/assignments/submissions/**").hasAnyAuthority("ADMIN", "TEACHER", "STUDENT", "PARENT")
                .requestMatchers(HttpMethod.POST, "/api/assignments/**").hasAnyAuthority("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.PUT, "/api/assignments/**").hasAnyAuthority("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.DELETE, "/api/assignments/**").hasAnyAuthority("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.GET, "/api/assignments/**").hasAnyAuthority("ADMIN", "TEACHER", "STUDENT", "PARENT")

                .requestMatchers(HttpMethod.GET, "/api/fee-transactions/**", "/api/fee-structure/**").hasAnyAuthority("ADMIN", "STUDENT", "PARENT")
                .requestMatchers("/api/fee-transactions/**", "/api/fee-structure/**", "/api/transport/**").hasAuthority("ADMIN")

                .requestMatchers(HttpMethod.POST, "/api/upload").hasAnyAuthority("ADMIN", "TEACHER", "STUDENT")
                .requestMatchers(HttpMethod.POST, "/api/upload/multiple").hasAnyAuthority("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.DELETE, "/api/upload/**").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET, "/uploads/**", "/api/uploads/**").authenticated()
                .requestMatchers("/uploads/**", "/api/uploads/**").denyAll()

                .requestMatchers(HttpMethod.GET, "/api/announcements/**", "/api/exams/**",
                    "/api/library/books/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/timetables/**", "/api/events/**")
                    .hasAnyAuthority("ADMIN", "TEACHER")
                .requestMatchers("/api/tenants/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/timetables/teacher/me").hasAnyAuthority("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.GET, "/api/timetables/class/**").hasAnyAuthority("ADMIN", "TEACHER", "STUDENT", "PARENT")
                .requestMatchers("/api/timetables/**").hasAuthority("ADMIN")
                .requestMatchers("/api/announcements/**", "/api/exams/**",
                    "/api/events/**").hasAnyAuthority("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.GET, "/api/questions/**").hasAnyAuthority("ADMIN", "TEACHER", "STUDENT")
                .requestMatchers("/api/questions/**").hasAnyAuthority("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/exam-attempts/exam/*/start").hasAuthority("STUDENT")
                .requestMatchers(HttpMethod.PUT, "/api/exam-attempts/*/answers").hasAuthority("STUDENT")
                .requestMatchers(HttpMethod.POST, "/api/exam-attempts/*/submit").hasAuthority("STUDENT")
                .requestMatchers(HttpMethod.GET, "/api/exam-attempts/mine").hasAuthority("STUDENT")
                .requestMatchers(HttpMethod.GET, "/api/exam-attempts/student/*/published").hasAnyAuthority("ADMIN", "TEACHER", "STUDENT", "PARENT")
                .requestMatchers("/api/exam-attempts/**").hasAnyAuthority("ADMIN", "TEACHER")
                .requestMatchers("/api/activities/**").hasAuthority("ADMIN")
                .requestMatchers("/api/library/books/**").hasAuthority("ADMIN")
                .requestMatchers("/api/library/issues/**", "/api/report-cards/**").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/notifications/user/*").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/notifications/*/read", "/api/notifications/user/*/read-all").authenticated()
                .requestMatchers("/api/messages/**", "/api/notifications/**").hasAuthority("ADMIN")
                .anyRequest().denyAll())
            .addFilterBefore(new CorrelationIdFilter(), CsrfFilter.class)
            .addFilterBefore(requestOriginValidationFilter, CsrfFilter.class)
            .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private void writeSecurityError(
            HttpServletResponse response,
            int status,
            String code,
            String message,
            String path) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), ApiErrorResponse.of(status, code, message, path));
    }
}

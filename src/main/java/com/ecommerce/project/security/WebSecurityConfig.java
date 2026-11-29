package com.ecommerce.project.security;

import com.ecommerce.project.entity.AppRole;
import com.ecommerce.project.entity.Role;
import com.ecommerce.project.entity.User;
import com.ecommerce.project.repository.RoleRepository;
import com.ecommerce.project.repository.UserRepository;
import com.ecommerce.project.security.jwt.AuthEntryPointJwt;
import com.ecommerce.project.security.jwt.AuthTokenFilter;
import com.ecommerce.project.security.rate_limit.RateLimitFilter;
import com.ecommerce.project.security.service.UserDetailsServiceImp;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.Set;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class WebSecurityConfig {

        private final AuthEntryPointJwt unauthorizedHandler;

        private final UserDetailsServiceImp userDetailsService;

        private final AuthTokenFilter authTokenFilter;

        private final RateLimitFilter rateLimitFilter;

        WebSecurityConfig(
                        AuthEntryPointJwt unauthorizedHandler,
                        UserDetailsServiceImp userDetailsService,
                        AuthTokenFilter authTokenFilter,
                        RateLimitFilter rateLimitFilter) {
                this.unauthorizedHandler = unauthorizedHandler;
                this.userDetailsService = userDetailsService;
                this.authTokenFilter = authTokenFilter;
                this.rateLimitFilter = rateLimitFilter;
        }

        @Bean
        DaoAuthenticationProvider authenticationProvider() {
                DaoAuthenticationProvider authenticationProvider = new DaoAuthenticationProvider();
                authenticationProvider.setUserDetailsService(userDetailsService);
                authenticationProvider.setPasswordEncoder(passwordEncoder());
                return authenticationProvider;
        }

        @Bean
        AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration)
                        throws Exception {
                return authenticationConfiguration.getAuthenticationManager();
        }

        @Bean
        public PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
        }

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
                http.csrf(csrf -> csrf.disable())
                                .cors(cors -> {
                                })
                                .exceptionHandling(exception -> exception.authenticationEntryPoint(unauthorizedHandler))
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .authorizeHttpRequests(authorizeRequests -> authorizeRequests
                                                // Without this, any unhandled exception is forwarded to /error and masked as 401 "Full authentication is required".
                                                .requestMatchers("/error").permitAll()
                                                .requestMatchers("/api/auth/**").permitAll()
                                                .requestMatchers("/v3/api-docs/**").permitAll()
                                                .requestMatchers("/api/public/**").permitAll()
                                                .requestMatchers("/api/stripe/webhook").permitAll()
                                                .requestMatchers("/api/auth/forgot-password", "/api/auth/reset-password").permitAll()
                                                .requestMatchers("/api/test/**").hasRole("ADMIN")
                                                .requestMatchers("/swagger-ui/**").hasRole("ADMIN")
                                                .requestMatchers("/images/**").hasRole("ADMIN")
                                                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                                                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                                                .anyRequest().authenticated());
                http.authenticationProvider(authenticationProvider());
                http.headers(headers -> headers.frameOptions(frameOptions -> frameOptions.sameOrigin()));
                http.addFilterBefore(authTokenFilter, UsernamePasswordAuthenticationFilter.class);
                http.addFilterAfter(rateLimitFilter, AuthTokenFilter.class);
                return http.build();
        }

        @Bean
        public WebSecurityCustomizer webSecurityCustomizer() {
                return (web -> web.ignoring().requestMatchers("/v2/api-docs")
                                .requestMatchers("/configuration/ui")
                                .requestMatchers("/swagger-resources/**")
                                .requestMatchers("/configuration/security")
                                .requestMatchers("/swagger-ui.html")
                                .requestMatchers("/webjars/**"));
        }
}

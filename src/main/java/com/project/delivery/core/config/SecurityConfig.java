package com.project.delivery.core.config;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.security.JwtAuthenticationEntryPoint;
import com.project.delivery.core.security.JwtAuthenticationFilter;
import jakarta.servlet.DispatcherType;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.ProviderNotFoundException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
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

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final CorsConfig corsConfig;
    private final AppProperties appProperties;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean("customerAuthManager")
    public AuthenticationManager customerAuthManager(PasswordEncoder passwordEncoder,
                                                     @Qualifier("customerUserDetailsService") UserDetailsService customerService) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(customerService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean("shipperAuthManager")
    public AuthenticationManager shipperAuthManager(PasswordEncoder passwordEncoder,
                                                    @Qualifier("shipperUserDetailsService") UserDetailsService shipperService) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(shipperService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean("adminAuthManager")
    public AuthenticationManager adminAuthManager(PasswordEncoder passwordEncoder,
                                                  @Qualifier("adminAccountUserDetailsService") UserDetailsService adminService) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(adminService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean("authenticationManager")
    @Primary
    public AuthenticationManager authenticationManager() {
        return authentication -> {
            throw new ProviderNotFoundException(
                    "Use a specific AuthenticationManager: customerAuthManager, shipperAuthManager, or adminAuthManager"
            );
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfig.corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(getPublicUris()).permitAll()
                        .requestMatchers("/customer/**", "/receiver/**")
                        .hasAuthority(AccountType.CUSTOMER.accountAuthority())
                        .requestMatchers("/shipper/**")
                        .hasAuthority(AccountType.SHIPPER.accountAuthority())
                        .requestMatchers("/admin/**")
                        .hasAuthority(AccountType.ADMIN.accountAuthority())
                        .requestMatchers("/notifications/**")
                        .hasAnyAuthority(
                                AccountType.CUSTOMER.accountAuthority(),
                                AccountType.SHIPPER.accountAuthority()
                        )
                        .anyRequest().denyAll())
                .exceptionHandling(ex -> ex.authenticationEntryPoint(jwtAuthenticationEntryPoint))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter>
    jwtAuthenticationFilterRegistration() {
        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                new FilterRegistrationBean<>(
                        jwtAuthenticationFilter
                );

        registration.setEnabled(false);
        return registration;
    }

    private String[] getPublicUris() {
        return appProperties.getSecurity().getPublicUris().toArray(new String[0]);
    }
}

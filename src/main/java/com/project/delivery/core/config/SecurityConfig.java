package com.project.delivery.core.config;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.security.BearerAuthenticationFailureHandler;
import com.project.delivery.core.security.JwtAuthenticationEntryPoint;
import com.project.delivery.core.security.KeycloakAuthenticationManager;
import jakarta.servlet.DispatcherType;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final KeycloakAuthenticationManager keycloakAuthenticationManager;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final BearerAuthenticationFailureHandler bearerAuthenticationFailureHandler;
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

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfig.corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(getPublicUris()).permitAll()
                        .requestMatchers("/customer/**")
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
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                        .accessDeniedHandler(new AccessDeniedHandlerImpl()))
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .authenticationManagerResolver(request -> keycloakAuthenticationManager)
                        .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                        .withObjectPostProcessor(bearerFailureHandling()));

        return http.build();
    }

    private ObjectPostProcessor<BearerTokenAuthenticationFilter> bearerFailureHandling() {
        return new ObjectPostProcessor<>() {
            @Override
            public <O extends BearerTokenAuthenticationFilter> O postProcess(O filter) {
                filter.setAuthenticationFailureHandler(bearerAuthenticationFailureHandler);
                return filter;
            }
        };
    }

    private String[] getPublicUris() {
        return appProperties.getSecurity().getPublicUris().toArray(new String[0]);
    }
}

package com.dhruven.bookstore.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.dhruven.bookstore.security.JwtAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig
{
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter)
    {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception
    {
        http
            .csrf(csrf -> csrf.disable())

            .formLogin(form -> form.disable())

            .httpBasic(basic -> basic.disable())

            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            .authorizeHttpRequests(auth -> auth
            		
            		
            		// Swagger / OpenAPI public endpoints
            		.requestMatchers(
            		    "/swagger-ui/**",
            		    "/swagger-ui.html",
            		    "/v3/api-docs/**"
            		).permitAll()
            		

            	    // Public authentication APIs
            	    .requestMatchers(HttpMethod.POST,
            	            "/api/auth/register",
            	            "/api/auth/login").permitAll()

            	    // Public book browsing APIs
            	    .requestMatchers(HttpMethod.GET,
            	            "/api/books",
            	            "/api/books/**").permitAll()

            	    // Admin book management APIs
            	    .requestMatchers(HttpMethod.POST,
            	            "/api/books",
            	            "/api/books/**").hasRole("ADMIN")

            	    .requestMatchers(HttpMethod.PUT,
            	            "/api/books/**").hasRole("ADMIN")

            	    .requestMatchers(HttpMethod.DELETE,
            	            "/api/books/**").hasRole("ADMIN")

            	    // Customer order placement
            	    .requestMatchers(HttpMethod.POST,
            	            "/api/orders").hasRole("CUSTOMER")

            	    // Customer order history
            	    .requestMatchers(HttpMethod.GET,
            	            "/api/orders/my-orders").hasRole("CUSTOMER")

            	    // Admin order management
            	    .requestMatchers(HttpMethod.GET,
            	            "/api/orders").hasRole("ADMIN")

            	    .requestMatchers(HttpMethod.PATCH,
            	            "/api/orders/*/status").hasRole("ADMIN")

            	    // Customer and Admin order access
            	    .requestMatchers(HttpMethod.GET,
            	            "/api/orders/*").hasAnyRole("CUSTOMER", "ADMIN")

            	    .requestMatchers(HttpMethod.PATCH,
            	            "/api/orders/*/cancel")
            	            .hasAnyRole("CUSTOMER", "ADMIN")
            	            
            	    // Payment Management
            	     .requestMatchers(HttpMethod.POST, "/api/payments")
            	     .hasRole("CUSTOMER")

            	     .requestMatchers(HttpMethod.GET, "/api/payments/order/*")
            	     .hasAnyRole("CUSTOMER", "ADMIN")

            	    // Deny all other requests
            	    .anyRequest().denyAll()
            	    
            	    
            	)

            .exceptionHandling(exception -> exception
                .authenticationEntryPoint((request, response, ex) -> {
                    response.setStatus(401);
                    response.setContentType("application/json");
                    response.getWriter().write(
                        "{\"status\":401,\"message\":\"Authentication required\"}");
                })

                .accessDeniedHandler((request, response, ex) -> {
                    response.setStatus(403);
                    response.setContentType("application/json");
                    response.getWriter().write(
                        "{\"status\":403,\"message\":\"Access denied\"}");
                })
            )

            .addFilterBefore(jwtAuthenticationFilter,
                    UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration)
            throws Exception
    {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter>
            jwtFilterRegistration()
    {
        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                new FilterRegistrationBean<>(jwtAuthenticationFilter);

        registration.setEnabled(false);

        return registration;
    }
}
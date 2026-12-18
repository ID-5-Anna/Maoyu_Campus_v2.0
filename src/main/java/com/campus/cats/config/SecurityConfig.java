package com.campus.cats.config;

import com.campus.cats.repository.AppUserRepository;
import com.campus.cats.service.UserProfileService;
import com.campus.cats.service.WelcomeService;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean UserDetailsService userDetailsService(AppUserRepository users) {
        return username -> users.findByUsernameIgnoreCase(username).map(user -> User.withUsername(user.getUsername())
                .password(user.getPasswordHash()).roles(user.getRole()).build())
                .orElseThrow(() -> new UsernameNotFoundException("账号或密码错误"));
    }
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http, UserProfileService profiles) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/background-slideshow.js", "/background-slideshow.css", "/media/**", "/login.html", "/auth.js", "/auth.css", "/api/auth/csrf", "/api/auth/me", "/api/auth/register", "/api/auth/login", "/error").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/cats").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/cats/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/cats/**", "/api/photos/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .formLogin(form -> form.loginPage("/login.html").loginProcessingUrl("/api/auth/login")
                .successHandler((request, response, authentication) -> {
                    profiles.recordLogin(authentication.getName());
                    // Server-side flag makes the welcome card reliable even if the login page is cached.
                    request.getSession(true).setAttribute(WelcomeService.SESSION_KEY, Boolean.TRUE);
                    response.setContentType("application/json;charset=UTF-8"); response.getWriter().write("{\"ok\":true}");
                })
                .failureHandler((request, response, error) -> {
                    response.setStatus(401); response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"message\":\"账号或密码错误\"}");
                }))
            .logout(logout -> logout.logoutUrl("/api/auth/logout").deleteCookies("JSESSIONID").logoutSuccessHandler((request, response, authentication) -> response.setStatus(204)))
            .exceptionHandling(errors -> errors.authenticationEntryPoint((request, response, error) -> {
                if (request.getRequestURI().startsWith("/api/") || request.getRequestURI().startsWith("/_AMapService/")) response.sendError(401);
                else response.sendRedirect("/login.html");
            }));
        return http.build();
    }
}

package com.most.modlitwa_wstawiennicza.intencje.config;

import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.JdbcUserDetailsManager;
import org.springframework.security.provisioning.UserDetailsManager;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.SecurityFilterChain;

import javax.sql.DataSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("#{systemEnvironment['ADMIN_USERNAME'] ?: 'admin'}")
    private String adminUsername;

    @Value("#{systemEnvironment['ADMIN_PASSWORD'] ?: 'password'}")
    private String adminPassword;

    @Autowired
    private UserDetailsManager userDetailsManager;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsManager users(DataSource dataSource) {
        JdbcUserDetailsManager mgr = new JdbcUserDetailsManager(dataSource);
        // domyślne zapytania JdbcUserDetailsManager pasują do poniższych tabel,
        // ale można je dostosować jeśli potrzebujesz innego schematu:
        // mgr.setUsersByUsernameQuery(...);
        // mgr.setAuthoritiesByUsernameQuery(...);
        return mgr;
    }

    @PostConstruct
    public void ensureAdminAccount() {
        if (!userDetailsManager.userExists(adminUsername)) {
            UserDetails admin = User.builder()
                    .username(adminUsername)
                    .password(passwordEncoder().encode(adminPassword))
                    .roles("ADMIN")
                    .build();
            userDetailsManager.createUser(admin);
        }
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
                .anyRequest().permitAll()
            )
            .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}
package com.most.modlitwa_wstawiennicza.intencje.service;

import com.most.modlitwa_wstawiennicza.intencje.dto.UserDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.provisioning.UserDetailsManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class UserService {

    private final UserDetailsManager userDetailsManager;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserDetailsManager userDetailsManager, JdbcTemplate jdbc, PasswordEncoder passwordEncoder) {
        this.userDetailsManager = userDetailsManager;
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UserDto> listUsers() {
        List<UserDto> result = new ArrayList<>();
        List<Map<String, Object>> users = jdbc.queryForList("SELECT username, enabled FROM users");
        for (Map<String, Object> row : users) {
            String username = (String) row.get("username");
            Boolean enabled = (Boolean) row.get("enabled");
            List<String> roles = jdbc.queryForList(
                    "SELECT authority FROM authorities WHERE username = ?",
                    String.class, username);
            result.add(new UserDto(username, enabled, roles, null));
        }
        return result;
    }

    public void createUser(UserDto dto) {
        if (dto.getUsername() == null || dto.getPassword() == null) {
            throw new IllegalArgumentException("username and password required");
        }
        String encoded = passwordEncoder.encode(dto.getPassword());
        UserDetails user = User.builder()
                .username(dto.getUsername())
                .password(encoded)
                .roles(dto.getRoles() == null || dto.getRoles().isEmpty() ? new String[]{"ADMIN"} : dto.getRoles().toArray(new String[0]))
                .disabled(Boolean.FALSE.equals(dto.getEnabled()))
                .build();
        userDetailsManager.createUser(user);
        // zapisz roley w tabeli authorities jeśli JdbcUserDetailsManager ich nie zapisuje automatycznie
        // (zazwyczaj JdbcUserDetailsManager zapisuje authorities przy createUser)
    }

    public void updatePassword(String username, String newPassword) {
        UserDetails existing = userDetailsManager.loadUserByUsername(username);
        UserDetails updated = User.withUserDetails(existing)
                .password(passwordEncoder.encode(newPassword))
                .build();
        userDetailsManager.updateUser(updated);
    }

    public void deleteUser(String username) {
        userDetailsManager.deleteUser(username);
    }
}
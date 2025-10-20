package com.most.modlitwa_wstawiennicza.intencje.controller;

import com.most.modlitwa_wstawiennicza.intencje.dto.UserDto;
import com.most.modlitwa_wstawiennicza.intencje.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
public class UserAdminController {

    private final UserService userService;

    public UserAdminController(UserService userService) {
        this.userService = userService;
    }

    // listuj użytkowników
    @GetMapping
    public ResponseEntity<List<UserDto>> list() {
        return ResponseEntity.ok(userService.listUsers());
    }

    // tworzenie użytkownika (body: username,password,roles (optional), enabled (optional))
    @PostMapping
    public ResponseEntity<Void> create(@RequestBody UserDto dto) {
        userService.createUser(dto);
        return ResponseEntity.status(201).build();
    }

    // zmiana hasła
    @PutMapping("/{username}/password")
    public ResponseEntity<Void> changePassword(@PathVariable String username, @RequestBody UserDto dto) {
        if (dto.getPassword() == null) return ResponseEntity.badRequest().build();
        userService.updatePassword(username, dto.getPassword());
        return ResponseEntity.noContent().build();
    }

    // usuń użytkownika
    @DeleteMapping("/{username}")
    public ResponseEntity<Void> delete(@PathVariable String username) {
        userService.deleteUser(username);
        return ResponseEntity.noContent().build();
    }
}
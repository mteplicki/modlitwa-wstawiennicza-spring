package com.most.modlitwa_wstawiennicza.intencje.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {
    private String username;
    private Boolean enabled;
    private List<String> roles;
    // password tylko przy tworzeniu/aktualizacji
    private String password;
}
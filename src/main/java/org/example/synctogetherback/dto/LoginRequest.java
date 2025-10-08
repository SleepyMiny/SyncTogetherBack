package org.example.synctogetherback.dto;

import jakarta.validation.constraints.NotBlank;

public class LoginRequest   {
    @NotBlank
    public String password;
}

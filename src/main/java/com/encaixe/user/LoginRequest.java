package com.encaixe.user;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "O e-mail é obrigatório")
        String email,

        @NotBlank(message = "A senha é obrigatória")
        String password
) {
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + "]";
    }
}
